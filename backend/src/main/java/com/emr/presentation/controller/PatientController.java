package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.application.service.PatientAppointmentController;
import com.emr.application.service.PatientInfoController;
import com.emr.application.service.PatientOrderController;
import com.emr.application.service.PatientRecordController;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PatientMapper;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * REST API - 患者业务控制器
 *
 * 本控制器负责患者角色的所有业务操作，包括:
 * 1. 预约管理: 查看预约列表、创建预约、取消预约、签到报到、删除预约
 * 2. 病历管理: 查看病历/处方列表和详情
 * 3. 药品订单管理: 查看药品订单列表和详情
 * 4. 个人信息管理: 查看/修改个人资料、删除账号
 * 5. 基础数据查询: 病房列表
 *
 * 请求基础路径: /api/patient
 * 所有接口需要患者角色登录后才能访问，通过HttpSession中的patientUserId进行身份识别
 */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class PatientController {

    private final PatientAppointmentController appointmentController;
    private final PatientOrderController orderController;
    private final PatientInfoController infoController;
    private final PatientRecordController recordController;
    private final PatientMapper patientMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final WardMapper wardMapper;

    /**
     * 从HttpSession中提取当前登录患者的ID
     *
     * 优先从专门的 patientUserId 属性获取，若不存在则根据 role 属性判断。
     * 这种双重校验确保在不同登录流程下都能正确识别患者身份。
     *
     * @param session 当前HTTP会话
     * @return 患者ID，若非患者角色则返回null
     */
    private Long getPatientId(HttpSession session) {
        Long patientId = (Long) session.getAttribute("patientUserId");
        if (patientId != null) return patientId;
        return "patient".equals(session.getAttribute("role")) ? (Long) session.getAttribute("userId") : null;
    }

    /**
     * 查询患者预约列表
     * GET /api/patient/appointments
     *
     * 权限: 需要患者登录
     *
     * 业务流程:
     *   查询当前患者的所有预约记录，包含预约时间、医生姓名、科室、状态等信息
     *
     * 响应: ActionResult
     *   payload 包含 appointments 列表
     */
    @GetMapping("/appointments")
    public ActionResult getAppointments(HttpSession session) {
        Long patientId = getPatientId(session);
        List<Appointment> appointments = appointmentController.getAppointmentByPatientId(patientId);
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    /**
     * 创建预约（挂号）
     * POST /api/patient/appointments
     *
     * 权限: 需要患者登录
     *
     * 请求体 (JSON):
     *   - doctorId: 医生ID（必填）
     *   - departmentId: 科室ID（必填）
     *   - appointmentDate: 预约日期时间（必填，格式: yyyy-MM-dd HH:mm:ss）
     *
     * 业务流程:
     *   1. 校验预约日期在未来
     *   2. 创建预约记录，状态初始为"待就诊"
     *   3. 同一患者不能在同一时段重复预约同一医生
     *
     * 响应: ActionResult
     *   成功时返回预约详情
     */
    @PostMapping("/appointments")
    public ActionResult createAppointment(@RequestBody Map<String, Object> body, HttpSession session) {
        Long patientId = getPatientId(session);
        Long doctorId = parseLong(body.get("doctorId"));
        Long departmentId = parseLong(body.get("departmentId"));
        LocalDateTime appointmentDate = parseDateTime(body.get("appointmentDate"));
        return appointmentController.createAppointment(patientId, doctorId, departmentId, appointmentDate);
    }

    /**
     * 取消预约
     * PUT /api/patient/appointments/{id}/cancel
     *
     * 权限: 需要患者登录，且只能取消本人的预约
     *
     * 路径参数:
     *   - id: 预约记录ID
     *
     * 业务流程:
     *   1. 校验预约是否属于当前患者
     *   2. 校验预约状态（已完成的预约不可取消）
     *   3. 将预约状态更新为"已取消"
     *
     * 响应: ActionResult
     */
    @PutMapping("/appointments/{id}/cancel")
    public ActionResult cancelAppointment(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        return appointmentController.cancelAppointmentById(id, patientId);
    }

    /**
     * 患者签到报到（自助签到）
     * POST /api/patient/appointments/{id}/check-in
     *
     * 权限: 需要患者登录，且只能签到本人的预约
     *
     * 路径参数:
     *   - id: 预约记录ID
     *
     * 业务流程:
     *   1. 校验预约是否属于当前患者
     *   2. 校验预约状态为"待就诊"
     *   3. 将预约状态更新为"已签到"
     *   4. 创建签到记录，按签到时间排队等候就诊
     *
     * 响应: ActionResult
     *   成功时返回签到成功消息
     */
    @PostMapping("/appointments/{id}/check-in")
    public ActionResult selfCheckIn(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        return appointmentController.selfCheckIn(patientId, id);
    }

    /**
     * 删除预约记录
     * DELETE /api/patient/appointments/{id}
     *
     * 权限: 需要患者登录，且只能删除本人的预约
     *
     * 路径参数:
     *   - id: 预约记录ID
     *
     * 业务流程:
     *   1. 校验预约是否属于当前患者
     *   2. 仅允许删除"已取消"或"已完成"状态的预约
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/appointments/{id}")
    public ActionResult deleteAppointment(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        return appointmentController.deleteAppointmentById(id, patientId);
    }

    /**
     * 查询病历列表（处方记录）
     * GET /api/patient/medical-records
     *
     * 权限: 需要患者登录
     *
     * 请求参数:
     *   - date (可选): 按日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   查询当前患者的所有病历记录，支持按日期筛选
     *
     * 响应: ActionResult
     *   payload 包含 records 列表，每条记录包含诊断、处方、医生等信息
     */
    @GetMapping("/medical-records")
    public ActionResult getMedicalRecords(@RequestParam(required = false) String date,
                                           HttpSession session) {
        Long patientId = getPatientId(session);
        List<MedicalRecord> records = recordController.getMedicalRecordByPatientIdAndDate(patientId, date);
        return ActionResult.ok("ok", Map.of("records", records));
    }

    /**
     * 查询病历详情
     * GET /api/patient/medical-records/{id}
     *
     * 权限: 需要患者登录，且只能查看本人的病历
     *
     * 路径参数:
     *   - id: 病历记录ID
     *
     * 业务流程:
     *   1. 查询病历详细信息
     *   2. 查询关联的药品名称列表
     *
     * 响应: ActionResult
     *   payload 包含:
     *     - record: 病历完整信息
     *     - medications: 开具的药品名称列表
     */
    @GetMapping("/medical-records/{id}")
    public ActionResult getMedicalRecordDetail(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        MedicalRecord record = recordController.getMedicalRecordDetailById(id);
        if (record == null || !Objects.equals(record.getPatientId(), patientId)) {
            return ActionResult.fail("未找到医疗记录");
        }
        List<String> medications = orderDetailMapper.getMedicationNamesByMedicalRecordId(id);
        return ActionResult.ok("ok", Map.of("record", record, "medications", medications));
    }

    /**
     * 查询药品订单列表
     * GET /api/patient/drug-orders
     *
     * 权限: 需要患者登录
     *
     * 请求参数:
     *   - doctorName (可选): 按开单医生姓名过滤
     *
     * 业务流程:
     *   1. 查询当前患者的所有药品订单
     *   2. 若传入doctorName，在内存中进一步按医生姓名筛选
     *
     * 响应: ActionResult
     *   payload 包含 orders 列表，每条记录包含订单状态、药品明细、费用等
     */
    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String doctorName,
                                        HttpSession session) {
        Long patientId = getPatientId(session);
        List<MedicationOrder> orders = orderController.getMedicationOrderByPatientId(patientId);
        if (doctorName != null && !doctorName.trim().isEmpty()) {
            String keyword = doctorName.trim();
            orders = orders.stream()
                    .filter(order -> order.getDoctorName() != null && order.getDoctorName().contains(keyword))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    /**
     * 查询药品订单详情
     * GET /api/patient/drug-orders/{id}
     *
     * 权限: 需要患者登录，且只能查看本人的订单
     *
     * 路径参数:
     *   - id: 药品订单ID
     *
     * 业务流程:
     *   查询订单主记录和所有药品明细（药品名称、数量、剂量、单价等）
     *
     * 响应: ActionResult
     *   payload 包含:
     *     - order: 订单基本信息
     *     - details: 订单明细列表
     */
    @GetMapping("/drug-orders/{id}")
    public ActionResult getDrugOrderDetail(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        MedicationOrder order = orderController.getMedicationOrderDetailById(id);
        if (order == null || !Objects.equals(order.getPatientId(), patientId)) return ActionResult.fail("未找到订单信息");
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(id);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    /**
     * 患者确认取药（禁用）
     * PUT /api/patient/drug-orders/{id}/pickup
     *
     * 设计说明:
     *   出于医疗安全考虑，患者不能自行确认取药。
     *   药品发放必须由护士完成，确保药品发放的正确性和可追溯性。
     *   此接口保留仅用于向前端返回明确的错误提示。
     *
     * 响应: ActionResult.fail
     *   固定返回提示，引导患者联系护士
     */
    @PutMapping("/drug-orders/{id}/pickup")
    public ActionResult confirmPickup(@PathVariable Long id, HttpSession session) {
        return ActionResult.fail("患者不能自行确认取药，请由护士完成取药确认");
    }

    /**
     * 查询患者个人资料
     * GET /api/patient/profile
     *
     * 权限: 需要患者登录
     *
     * 业务流程:
     *   查询当前患者的完整个人信息（姓名、年龄、性别、联系方式、身份证号等）
     *
     * 响应: ActionResult
     *   payload 包含 patient 对象
     */
    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long patientId = getPatientId(session);
        Patient patient = patientMapper.getByPatientId(patientId);
        if (patient == null) return ActionResult.fail("未找到患者信息");
        return ActionResult.ok("ok", Map.of("patient", patient));
    }

    /**
     * 修改患者个人资料
     * PUT /api/patient/profile
     *
     * 权限: 需要患者登录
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
        Long patientId = getPatientId(session);
        String newContact = body.get("newContact");
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        return infoController.updateUserInfo(patientId, newContact, oldPassword, newPassword);
    }

    /**
     * 删除患者账号（注销）
     * DELETE /api/patient/profile
     *
     * 权限: 需要患者登录
     *
     * 请求体 (JSON):
     *   - password: 登录密码（用于验证身份）
     *
     * 业务流程:
     *   1. 验证密码
     *   2. 删除患者登录账号
     *   3. 若成功，注销当前Session
     *
     * 注意: 历史病历和订单记录会被保留，仅删除登录账号
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/profile")
    public ActionResult deleteProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long patientId = getPatientId(session);
        String password = body.get("password");
        ActionResult result = infoController.deleteAccount(patientId, password);
        if (result.isSuccess()) session.invalidate();
        return result;
    }

    /**
     * 查询病房列表
     * GET /api/patient/wards
     *
     * 权限: 需要患者登录
     *
     * 业务流程:
     *   查询所有病房信息，供患者查看病房类型和费用参考
     *
     * 响应: List<Ward>
     *   包含病房的 id、type、location、totalCapacity、availableBeds、cost 等信息
     */
    @GetMapping("/wards")
    public List<Ward> getWards() {
        return wardMapper.selectList(null);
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
     * 将Object解析为LocalDateTime
     *
     * 支持两种格式:
     *   - "yyyy-MM-dd"（自动追加 "23:59:59" 作为截止时间）
     *   - "yyyy-MM-dd HH:mm:ss"（完整日期时间）
     *
     * @param value 日期字符串或空值
     * @return LocalDateTime对象，解析失败或为空时返回null
     */
    private LocalDateTime parseDateTime(Object value) {
        if (value == null) return null;
        String text = value.toString().trim();
        if (text.isEmpty()) return null;
        if (text.length() == 10) {
            return LocalDateTime.parse(text + " 23:59:59", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

}
