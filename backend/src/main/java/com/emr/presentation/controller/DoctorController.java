package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.application.service.DoctorInfoController;
import com.emr.application.service.DoctorMedicationOrderController;
import com.emr.application.service.DoctorTreatmentController;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Pharmacy;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PharmacyMapper;
import com.emr.infrastructure.mapper.WardMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * REST API - 医生业务控制器
 *
 * 本控制器负责医生角色的所有业务操作，包括:
 * 1. 住院管理: 查看住院患者、办理出院
 * 2. 预约管理: 查看预约列表、完成就诊
 * 3. 处方管理: 开具处方、查看处方列表和详情
 * 4. 药品订单管理: 创建药品订单、查看订单、取消订单
 * 5. 个人信息管理: 查看/修改个人资料、删除账号
 * 6. 基础数据查询: 病房列表、药品列表、药房列表
 *
 * 请求基础路径: /api/doctor
 * 所有接口需要医生角色登录后才能访问，通过HttpSession中的doctorUserId进行身份识别
 */
@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorTreatmentController treatmentController;
    private final DoctorMedicationOrderController medicationOrderController;
    private final DoctorInfoController infoController;
    private final DoctorMapper doctorMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final WardMapper wardMapper;
    private final DrugMapper drugMapper;
    private final PharmacyMapper pharmacyMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final NursingRecordMapper nursingRecordMapper;

    /**
     * 从HttpSession中提取当前登录医生的ID
     *
     * 优先从专门的 doctorUserId 属性获取，若不存在则根据 role 属性判断。
     * 这种双重校验确保在不同登录流程下都能正确识别医生身份。
     *
     * @param session 当前HTTP会话
     * @return 医生ID，若非医生角色则返回null
     */
    private Long getDoctorId(HttpSession session) {
        Long doctorId = (Long) session.getAttribute("doctorUserId");
        if (doctorId != null) return doctorId;
        return "doctor".equals(session.getAttribute("role")) ? (Long) session.getAttribute("userId") : null;
    }

    /**
     * 查询当前医生的住院患者列表
     * GET /api/doctor/inpatients
     *
     * 权限: 需要医生登录
     *
     * 业务流程:
     *   根据当前医生ID查询所有处于住院状态（未出院）的患者记录
     *
     * 响应: ActionResult
     *   payload 包含 inpatients 列表，每条记录包含患者信息、入院日期、病房等
     */
    @GetMapping("/inpatients")
    public ActionResult getInpatients(HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<AdmissionRecord> admissions = admissionRecordMapper.getActiveAdmissionsByDoctorId(doctorId);
        return ActionResult.ok("ok", Map.of("inpatients", admissions));
    }

    /**
     * 办理患者出院
     * PUT /api/doctor/discharge
     *
     * 权限: 需要医生登录
     *
     * 请求体 (JSON):
     *   - admissionId (可选): 住院记录ID，用于精确指定出院患者
     *   - appointmentId (可选): 预约ID，用于匹配待出院的住院记录
     *   - patientId (可选): 患者ID，用于匹配待出院的住院记录
     *   （当admissionId为空时，系统优先根据appointmentId再根据patientId匹配）
     *
     * 业务流程:
     *   1. 根据admissionId精确查找，或根据appointmentId/patientId模糊匹配
     *   2. 校验住院记录状态（已出院患者不可重复出院）
     *   3. 计算住院天数（最少按1天计费）
     *   4. 计算药品总费用（统计住院期间的药品订单费用）
     *   5. 计算住院费用（病房费用 x 住院天数）
     *   6. 计算总费用 = 药品总费用 + 住院费用
     *   7. 更新住院记录状态为"已出院"，释放床位
     *   8. 更新关联的医护关系和病历状态
     *
     * 响应: ActionResult
     *   成功时 payload 包含:
     *     - totalFee: 总费用
     *     - drugTotal: 药品费用
     *     - stayTotal: 住院费用
     *     - stayDays: 住院天数
     */
    @PutMapping("/discharge")
    public ActionResult discharge(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long admissionId = parseLong(body.get("admissionId"));
        Long appointmentId = parseLong(body.get("appointmentId"));
        Long patientId = parseLong(body.get("patientId"));

        AdmissionRecord admission = null;
        if (admissionId != null) {
            admission = admissionRecordMapper.getAdmissionDetailById(admissionId);
        } else {
            List<AdmissionRecord> activeAdmissions = admissionRecordMapper.getActiveAdmissionsByDoctorId(doctorId);
            for (AdmissionRecord candidate : activeAdmissions) {
                boolean sameAppointment = appointmentId != null && Objects.equals(candidate.getAppointmentId(), appointmentId);
                boolean samePatient = patientId != null && Objects.equals(candidate.getPatientId(), patientId);
                if (sameAppointment || samePatient) {
                    admission = candidate;
                    break;
                }
            }
        }

        if (admission == null) return ActionResult.fail("未找到住院记录");
        if (admission.getDischargeDate() != null || "已出院".equals(admission.getStatus())) {
            return ActionResult.fail("该患者已出院");
        }
        LocalDateTime dischargeDate = LocalDateTime.now();
        BigDecimal drugTotal = medicationOrderMapper.sumMedicationCostByPatientBetween(
                admission.getPatientId(), admission.getAdmissionDate(), dischargeDate);
        Ward ward = wardMapper.selectById(admission.getWardId());
        BigDecimal wardCost = ward != null && ward.getCost() != null ? ward.getCost() : BigDecimal.ZERO;
        long days = admission.getAdmissionDate() == null
                ? 1
                : Math.max(1, ChronoUnit.DAYS.between(admission.getAdmissionDate().toLocalDate(), dischargeDate.toLocalDate()));
        BigDecimal stayTotal = wardCost.multiply(BigDecimal.valueOf(days));
        BigDecimal totalFee = drugTotal.add(stayTotal);

        treatmentController.updateAdmissionRecord(admission.getAdmissionId(), dischargeDate, "已出院");
        treatmentController.updateBedStatus(admission.getWardId(), true);
        admissionNurseRelationMapper.updateStatusByAdmissionId(admission.getAdmissionId(), "已结束");
        medicalRecordMapper.updateStatusByAdmissionId(admission.getAdmissionId(), "已出院", dischargeDate);
        if (admission.getAppointmentId() != null) {
            appointmentMapper.updateStatus(admission.getAppointmentId(), "已出院");
        } else if (appointmentId != null) {
            appointmentMapper.updateStatus(appointmentId, "已出院");
        }
        String message = "出院操作成功，总费用 " + totalFee + "，药品费用 " + drugTotal + "，住院费用 " + stayTotal;
        return ActionResult.ok(message, Map.of(
                "totalFee", totalFee,
                "drugTotal", drugTotal,
                "stayTotal", stayTotal,
                "stayDays", days
        ));
    }

    /**
     * 查询医生预约列表
     * GET /api/doctor/appointments
     *
     * 权限: 需要医生登录
     *
     * 请求参数:
     *   - date (可选): 预约日期（格式: yyyy-MM-dd），不传默认为当天
     *
     * 业务流程:
     *   根据医生ID和日期查询该医生在指定日期的所有预约记录
     *
     * 响应: ActionResult
     *   payload 包含 appointments 列表，每条记录包含患者信息、预约时间、状态等
     */
    @GetMapping("/appointments")
    public ActionResult getAppointments(@RequestParam(required = false) String date,
                                         HttpSession session) {
        Long doctorId = getDoctorId(session);
        if (doctorId == null) return ActionResult.fail("无医生权限");
        String queryDate = date != null && !date.isBlank() ? date : LocalDate.now().toString();
        List<Appointment> appointments = appointmentMapper.getAppointmentByDoctorIdAndDate(doctorId, queryDate);
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    /**
     * 完成就诊（结束当前诊疗）
     * PUT /api/doctor/appointments/{id}/complete
     *
     * 权限: 需要医生登录，且只能操作本人的预约
     *
     * 路径参数:
     *   - id: 预约记录ID
     *
     * 业务流程:
     *   1. 校验预约是否存在
     *   2. 校验预约是否属于当前医生（防止越权操作）
     *   3. 校验预约状态不能为"已完成"或非"就诊中"
     *   4. 校验是否已创建诊疗记录（处方/医嘱），确保不会空诊完成
     *   5. 更新病历状态为"已完成"，记录结束时间
     *   6. 更新预约状态为"已完成"
     *
     * 响应: ActionResult
     *   成功时返回 "就诊已完成"
     *   失败时返回具体原因（如未写处方、已重复完成等）
     */
    @PutMapping("/appointments/{id}/complete")
    public ActionResult completeConsultation(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!Objects.equals(appointment.getDoctorId(), doctorId)) return ActionResult.fail("无权操作该预约");
        if ("已完成".equals(appointment.getStatus())) return ActionResult.fail("该预约已完成，不能重复完成就诊");
        if (!"就诊中".equals(appointment.getStatus())) return ActionResult.fail("只有就诊中的预约可以完成就诊");
        MedicalRecord record = medicalRecordMapper.getRecordByAppointmentId(id);
        if (record == null) {
            return ActionResult.fail("请先写处方或诊疗记录，再完成就诊");
        }
        record.setStatus("已完成");
        record.setEndAt(LocalDateTime.now());
        medicalRecordMapper.updateById(record);
        appointmentMapper.updateStatus(id, "已完成");
        return ActionResult.ok("就诊已完成");
    }

    /**
     * 提交处方（开具诊疗记录）
     * POST /api/doctor/prescriptions
     *
     * 权限: 需要医生登录
     *
     * 请求体 (JSON):
     *   - patientId: 患者ID（必填）
     *   - appointmentId: 关联的预约ID（必填）
     *   - diagnosis: 诊断结果（必填）
     *   - treatmentPlan: 治疗方案
     *   - prescriptionContent: 处方内容
     *   - needAdmission: 是否需要住院（布尔值）
     *   - wardId: 病房ID（需要住院时必填）
     *   - wardType: 病房类型
     *
     * 业务流程:
     *   1. 创建诊疗记录（病历）
     *   2. 若needAdmission为true，同时创建住院记录并分配床位
     *   3. 关联预约记录
     *
     * 响应: ActionResult
     *   成功时返回处方创建成功消息和相关记录信息
     */
    @PostMapping("/prescriptions")
    public ActionResult submitPrescription(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long patientId = parseLong(body.get("patientId"));
        Long appointmentId = parseLong(body.get("appointmentId"));
        String diagnosis = asString(body.get("diagnosis"));
        String treatmentPlan = asString(body.get("treatmentPlan"));
        String prescriptionContent = asString(body.get("prescriptionContent"));
        boolean needAdmission = parseBoolean(body.get("needAdmission"));
        Long wardId = parseLong(body.get("wardId"));
        String wardType = asString(body.get("wardType"));

        return treatmentController.prescribeDrug(patientId, doctorId, appointmentId,
                diagnosis, treatmentPlan, prescriptionContent, needAdmission, wardId, wardType);
    }

    /**
     * 查询处方列表
     * GET /api/doctor/prescriptions
     *
     * 权限: 需要医生登录
     *
     * 请求参数:
     *   - patientName (可选): 按患者姓名模糊搜索
     *   - date (可选): 按日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   1. 若有patientName，按姓名模糊搜索诊疗记录
     *   2. 否则查询该医生的所有诊疗记录
     *   3. 若传入date参数，进一步按日期过滤
     *
     * 响应: ActionResult
     *   payload 包含 prescriptions 列表
     */
    @GetMapping("/prescriptions")
    public ActionResult getPrescriptions(@RequestParam(required = false) String patientName,
                                          @RequestParam(required = false) String date,
                                           HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<MedicalRecord> records = (patientName != null && !patientName.isEmpty())
                ? medicalRecordMapper.getRecordByDoctorIdAndName(doctorId, patientName)
                : medicalRecordMapper.getRecordByDoctorId(doctorId);
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        if (queryDate != null) {
            records = records.stream()
                    .filter(record -> isSameDate(record.getRecordDate(), queryDate))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("prescriptions", records));
    }

    /**
     * 查询处方详情
     * GET /api/doctor/prescriptions/{id}
     *
     * 权限: 需要医生登录，且只能查看本人的处方
     *
     * 路径参数:
     *   - id: 诊疗记录（病历）ID
     *
     * 业务流程:
     *   1. 查询病历详细信息和关联的药品订单
     *   2. 查询关联的药品明细
     *   3. 若有关联住院记录，同时返回住院信息和护理记录
     *
     * 响应: ActionResult
     *   payload 包含:
     *     - prescription: 病历基本信息
     *     - medications: 开具的药品名称列表
     *     - orders: 关联的药品订单列表
     *     - orderDetails: 每个订单的药品明细
     *     - nursingRecords: 护理记录（如有住院）
     *     - admission: 住院记录（如有住院）
     */
    @GetMapping("/prescriptions/{id}")
    public ActionResult getPrescriptionDetail(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        MedicalRecord record = medicalRecordMapper.getMedicalRecordDetailById(id);
        if (record == null || !Objects.equals(record.getDoctorId(), doctorId)) return ActionResult.fail("未找到处方信息");
        List<String> medications = orderDetailMapper.getMedicationNamesByMedicalRecordId(id);
        List<MedicationOrder> orders = medicationOrderMapper.getOrdersByMedicalRecordId(id);
        Map<Long, List<OrderDetail>> orderDetails = new HashMap<>();
        for (MedicationOrder order : orders) {
            orderDetails.put(order.getOrderId(), orderDetailMapper.getDetailByOrderId(order.getOrderId()));
        }
        AdmissionRecord admission = record.getAdmissionId() == null
                ? null
                : admissionRecordMapper.getAdmissionDetailById(record.getAdmissionId());
        List<NursingRecord> nursingRecords = record.getAdmissionId() == null
                ? List.of()
                : nursingRecordMapper.getByAdmissionId(record.getAdmissionId());
        Map<String, Object> payload = new HashMap<>();
        payload.put("prescription", record);
        payload.put("medications", medications);
        payload.put("orders", orders);
        payload.put("orderDetails", orderDetails);
        payload.put("nursingRecords", nursingRecords);
        if (admission != null) payload.put("admission", admission);
        return ActionResult.ok("ok", payload);
    }

    /**
     * 创建药品订单（开药）
     * POST /api/doctor/drug-orders
     *
     * 权限: 需要医生登录
     *
     * 请求体 (JSON):
     *   - patientId: 患者ID（必填）
     *   - pharmacyId: 药房ID
     *   - departmentId: 科室ID
     *   - appointmentId: 关联预约ID
     *   - medicalRecordId: 关联病历ID
     *   - diagnosis: 诊断结果
     *   - treatmentPlan: 治疗方案（advice的备选来源）
     *   - prescriptionContent: 处方内容（medicationInstruction的备选来源）
     *   - advice: 医嘱说明（优先使用，否则使用treatmentPlan）
     *   - medicationInstruction: 用药说明（优先使用，否则使用prescriptionContent）
     *   - drugItems: 药品明细列表，每项包含:
     *       - medicationId: 药品ID
     *       - medicationName: 药品名称
     *       - quantity: 数量
     *       - dosage: 剂量
     *       - frequency: 频率（每日次数）
     *
     * 业务流程:
     *   1. 创建药品订单主记录
     *   2. 为每种药品创建订单明细
     *   3. 关联病历记录和预约记录
     *   4. 自动扣减药品库存
     *
     * 响应: ActionResult
     *   成功时返回订单信息和各药品明细
     */
    @PostMapping("/drug-orders")
    public ActionResult createDrugOrder(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long patientId = parseLong(body.get("patientId"));
        Long pharmacyId = parseLong(body.get("pharmacyId"));
        Long departmentId = parseLong(body.get("departmentId"));
        Long appointmentId = parseLong(body.get("appointmentId"));
        Long medicalRecordId = parseLong(body.get("medicalRecordId"));
        String diagnosis = asString(body.get("diagnosis"));
        String treatmentPlan = asString(body.get("treatmentPlan"));
        String prescriptionContent = asString(body.get("prescriptionContent"));
        String advice = asString(body.get("advice"));
        String medicationInstruction = asString(body.get("medicationInstruction"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> drugItems = (List<Map<String, Object>>) body.get("drugItems");

        return treatmentController.createMedicationOrder(patientId, doctorId, pharmacyId,
                departmentId, appointmentId, medicalRecordId, diagnosis,
                firstNonBlank(advice, treatmentPlan),
                firstNonBlank(medicationInstruction, prescriptionContent),
                drugItems);
    }

    /**
     * 查询药品订单列表
     * GET /api/doctor/drug-orders
     *
     * 权限: 需要医生登录
     *
     * 请求参数（至少传一个）:
     *   - patientName (可选): 按患者姓名模糊搜索
     *   - orderId (可选): 按订单ID精确查询
     *   - date (可选): 按日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   1. 根据查询条件查询该医生创建的药品订单
     *   2. 若传入date，按日期进一步过滤
     *   3. 若传入orderId，精确查询该订单（需判断是否属于当前医生）
     *
     * 响应: ActionResult
     *   payload 包含 orders 列表
     */
    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String patientName,
                                       @RequestParam(required = false) Long orderId,
                                       @RequestParam(required = false) String date,
                                        HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<MedicationOrder> orders;
        if (patientName != null && !patientName.isEmpty()) {
            orders = medicationOrderController.getMedicationOrderByDoctorIdAndName(doctorId, patientName);
        } else if (orderId != null) {
            MedicationOrder order = medicationOrderController.getMedicationOrderDetailById(orderId);
            orders = order != null && Objects.equals(order.getDoctorId(), doctorId) ? List.of(order) : List.of();
        } else {
            orders = medicationOrderController.queryMedicationOrderByDoctorId(doctorId);
        }
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        if (queryDate != null) {
            orders = orders.stream()
                    .filter(order -> isSameDate(order.getOrderDate(), queryDate))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    /**
     * 查询药品订单详情
     * GET /api/doctor/drug-orders/{id}
     *
     * 权限: 需要医生登录，且只能查看本人创建的订单
     *
     * 路径参数:
     *   - id: 药品订单ID
     *
     * 业务流程:
     *   查询订单主记录和所有药品明细
     *
     * 响应: ActionResult
     *   payload 包含:
     *     - order: 订单基本信息
     *     - details: 订单明细列表（每种药品的数量、剂量等）
     */
    @GetMapping("/drug-orders/{id}")
    public ActionResult getDrugOrderDetail(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        MedicationOrder order = medicationOrderController.getMedicationOrderDetailById(id);
        if (order == null || !Objects.equals(order.getDoctorId(), doctorId)) return ActionResult.fail("未找到订单信息");
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(id);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    /**
     * 取消药品订单
     * PUT /api/doctor/drug-orders/{id}/cancel
     *
     * 权限: 需要医生登录，且只能取消本人创建的订单
     *
     * 路径参数:
     *   - id: 药品订单ID
     *
     * 业务流程:
     *   1. 校验订单状态（只能取消状态为"待取药"的订单）
     *   2. 将订单状态更新为"已取消"
     *   3. 恢复被占用的药品库存
     *
     * 响应: ActionResult
     *   成功时返回取消成功消息
     */
    @PutMapping("/drug-orders/{id}/cancel")
    public ActionResult cancelDrugOrder(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        return medicationOrderController.cancelMedicationOrder(id, doctorId);
    }

    /**
     * 查询医生个人资料
     * GET /api/doctor/profile
     *
     * 权限: 需要医生登录
     *
     * 业务流程:
     *   1. 根据Session中的医生ID查询医生完整信息
     *   2. 附加关联的护士列表（负责该医生的护士姓名和ID）
     *
     * 响应: ActionResult
     *   payload 包含 doctor 对象，含关联护士信息
     */
    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long doctorId = getDoctorId(session);
        if (doctorId == null) return ActionResult.fail("无医生权限");
        Doctor doctor = doctorMapper.getByDoctorId(doctorId);
        if (doctor == null) return ActionResult.fail("未找到医生信息");
        doctor.setNurseIds(doctorNurseRelationMapper.getNurseIdsByDoctorId(doctorId));
        doctor.setNurseNames(doctorNurseRelationMapper.getNurseNamesByDoctorId(doctorId));
        return ActionResult.ok("ok", Map.of("doctor", doctor));
    }

    /**
     * 修改医生个人资料
     * PUT /api/doctor/profile
     *
     * 权限: 需要医生登录
     *
     * 请求体 (JSON):
     *   - newContact: 新的联系方式
     *   - oldPassword: 原密码（修改密码时需要验证）
     *   - newPassword: 新密码
     *
     * 业务流程:
     *   1. 若传入newContact，更新联系方式
     *   2. 若传入newPassword，先验证原密码再更新新密码
     *
     * 响应: ActionResult
     *   成功时返回 "个人信息修改成功"
     */
    @PutMapping("/profile")
    public ActionResult updateProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        String newContact = body.get("newContact");
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        return infoController.updateUserInfo(doctorId, newContact, oldPassword, newPassword);
    }

    /**
     * 删除医生账号（注销）
     * DELETE /api/doctor/profile
     *
     * 权限: 需要医生登录
     *
     * 请求体 (JSON):
     *   - password: 登录密码（用于验证身份）
     *
     * 业务流程:
     *   1. 验证密码
     *   2. 删除医生登录账号
     *   3. 若成功，注销当前Session
     *
     * 注意: 历史诊疗记录会被保留，仅删除登录账号
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/profile")
    public ActionResult deleteProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        String password = body.get("password");
        ActionResult result = infoController.deleteAccount(doctorId, password);
        if (result.isSuccess()) session.invalidate();
        return result;
    }

    /**
     * 查询可用病房列表
     * GET /api/doctor/wards
     *
     * 权限: 需要医生登录
     *
     * 业务流程:
     *   查询所有可用床位大于0的病房，供医生安排患者住院时选择
     *
     * 响应: List<Ward>
     *   包含病房的 id、type、location、availableBeds、cost 等信息
     */
    @GetMapping("/wards")
    public List<Ward> getAvailableWards() {
        return wardMapper.getAvailableWards();
    }

    /**
     * 查询药品目录
     * GET /api/doctor/drugs
     *
     * 权限: 需要医生登录
     *
     * 业务流程:
     *   查询所有药品信息，供医生开药时选择
     *
     * 响应: List<Drug>
     *   包含药品的 id、name、price、stock、specification 等信息
     */
    @GetMapping("/drugs")
    public List<Drug> getDrugs() {
        return drugMapper.selectList(null);
    }

    /**
     * 查询药房列表
     * GET /api/doctor/pharmacies
     *
     * 权限: 需要医生登录
     *
     * 业务流程:
     *   查询所有药房信息，供医生开药时指定取药药房
     *
     * 响应: List<Pharmacy>
     *   包含药房的 id、name、location、contact 等信息
     */
    @GetMapping("/pharmacies")
    public List<Pharmacy> getPharmacies() {
        return pharmacyMapper.selectList(null);
    }

    // ==================== 工具方法 ====================

    /**
     * 将Object安全转换为Long类型
     * 支持Number类型和字符串类型的转换
     */
    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    /**
     * 将Object安全转换为boolean类型
     * 支持Boolean类型和字符串 "true"/"false" 的转换
     */
    private boolean parseBoolean(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean bool) return bool;
        return Boolean.parseBoolean(value.toString());
    }

    /**
     * 将Object安全转换为字符串，null时返回null
     */
    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    /**
     * 返回两个字符串中第一个非空的值
     * 优先返回first，若first为空则返回second
     */
    private String firstNonBlank(String first, String second) {
        if (!isBlank(first)) return first.trim();
        return isBlank(second) ? null : second.trim();
    }

    /**
     * 将字符串解析为LocalDate，解析失败或为空时返回null
     */
    private LocalDate parseOptionalDate(String value) {
        if (isBlank(value)) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /**
     * 判断LocalDateTime的日期部分是否与指定LocalDate相同
     */
    private boolean isSameDate(LocalDateTime value, LocalDate date) {
        return value != null && value.toLocalDate().equals(date);
    }

    /**
     * 判断字符串是否为null或空白
     */
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
