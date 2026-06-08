package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.Nurse;
import com.emr.domain.entity.NurseAccount;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NurseAccountMapper;
import com.emr.infrastructure.mapper.NurseMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * REST API - 护士业务控制器
 *
 * 本控制器负责护士角色的所有业务操作，包括:
 * 1. 个人信息管理: 查看/修改个人资料、删除账号
 * 2. 签到叫号管理: 查看今日签到队列、开始就诊（叫号）
 * 3. 药品订单管理: 查看药品订单列表和详情、确认患者取药
 * 4. 住院管理: 查看住院患者列表
 * 5. 护理记录管理: 查看和创建护理记录
 *
 * 请求基础路径: /api/nurse
 * 所有接口需要护士角色登录后才能访问，通过HttpSession中的nurseUserId进行身份识别
 *
 * 护士的核心职责:
 *   - 管理就诊排队: 按签到顺序叫号，确保一医一患
 *   - 药品发放确认: 确认患者已取药，完成订单流程
 *   - 住院护理: 记录住院患者的日常护理信息（生命体征、护理内容等）
 */
@RestController
@RequestMapping("/api/nurse")
@RequiredArgsConstructor
public class NurseController {

    private final AppointmentMapper appointmentMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final NursingRecordMapper nursingRecordMapper;
    private final NurseMapper nurseMapper;
    private final NurseAccountMapper nurseAccountMapper;

    // ==================== 个人信息管理 ====================

    /**
     * 查询护士个人资料
     * GET /api/nurse/profile
     *
     * 权限: 需要护士登录
     *
     * 业务流程:
     *   1. 查询护士完整个人信息
     *   2. 附加关联的账号信息（用户名、登录状态）
     *   3. 附加所负责的医生列表（医生姓名和ID）
     *
     * 响应: ActionResult
     *   payload 包含 nurse 对象，含关联医生和账号信息
     */
    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Nurse nurse = nurseMapper.getByNurseId(nurseId);
        if (nurse == null) return ActionResult.fail("未找到护士信息");
        attachAccountAndDoctors(nurse);
        return ActionResult.ok("ok", Map.of("nurse", nurse));
    }

    /**
     * 修改护士个人资料
     * PUT /api/nurse/profile
     *
     * 权限: 需要护士登录
     *
     * 请求体 (JSON):
     *   - newContact: 新的联系方式
     *   - oldPassword: 原密码（修改密码时需要验证）
     *   - newPassword: 新密码
     *
     * 业务流程:
     *   1. 若传入newContact，更新联系方式
     *   2. 若传入newPassword，先通过NurseAccount验证原密码再更新新密码
     *   3. 使用@Transactional确保联系方式和密码更新的原子性
     *
     * 响应: ActionResult
     *   成功时返回 "个人信息修改成功"
     */
    @PutMapping("/profile")
    @Transactional
    public ActionResult updateProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Nurse nurse = nurseMapper.getByNurseId(nurseId);
        if (nurse == null) return ActionResult.fail("未找到护士信息");

        String newContact = body.get("newContact");
        if (!isBlank(newContact)) {
            nurse.setContact(newContact.trim());
            nurseMapper.updateById(nurse);
        }

        String newPassword = body.get("newPassword");
        if (!isBlank(newPassword)) {
            NurseAccount account = nurseAccountMapper.getByNurseId(nurseId);
            if (account == null) return ActionResult.fail("账户信息不存在");
            if (!account.verifyPassword(body.get("oldPassword"))) {
                return ActionResult.fail("原密码错误");
            }
            account.setPassword(newPassword.trim());
            nurseAccountMapper.updateById(account);
        }

        return ActionResult.ok("个人信息修改成功");
    }

    /**
     * 删除护士账号（注销）
     * DELETE /api/nurse/profile
     *
     * 权限: 需要护士登录
     *
     * 请求体 (JSON):
     *   - password: 登录密码（用于验证身份）
     *
     * 业务流程:
     *   1. 通过NurseAccount验证密码
     *   2. 删除护士登录账号
     *   3. 若成功，注销当前Session
     *   4. 使用@Transactional确保操作的原子性
     *
     * 注意: 历史护理记录会被保留，仅删除登录账号
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/profile")
    @Transactional
    public ActionResult deleteProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        NurseAccount account = nurseAccountMapper.getByNurseId(nurseId);
        if (account == null) return ActionResult.fail("账户不存在");
        if (!account.verifyPassword(body == null ? null : body.get("password"))) {
            return ActionResult.fail("密码验证失败");
        }
        nurseAccountMapper.deleteById(account.getAccountId());
        session.invalidate();
        return ActionResult.ok("账号注销成功，历史护理记录已保留");
    }

    // ==================== 签到叫号管理 ====================

    /**
     * 查询今日签到队列（护士叫号视图）
     * GET /api/nurse/check-ins/today
     *
     * 权限: 需要护士登录
     *
     * 请求参数:
     *   - date (可选): 查询日期（格式: yyyy-MM-dd），不传默认为当天
     *
     * 业务流程:
     *   查询指定日期内该护士所负责医生的已签到预约记录，
     *   按签到时间排序，帮助护士判断下一个应该叫号的患者
     *
     * 响应: ActionResult
     *   payload 包含 appointments 列表，每条记录包含患者信息、签到时间、预约状态等
     */
    @GetMapping("/check-ins/today")
    public ActionResult getTodayCheckIns(@RequestParam(required = false) String date,
                                         HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        LocalDate queueDate;
        try {
            queueDate = isBlank(date) ? LocalDate.now() : LocalDate.parse(date);
        } catch (DateTimeParseException ex) {
            return ActionResult.fail("日期格式错误");
        }
        List<Appointment> queue = checkInRecordMapper.getTodayQueueByNurseId(nurseId, queueDate);
        return ActionResult.ok("ok", Map.of("appointments", queue));
    }

    /**
     * 护士签到（禁用）
     * POST /api/nurse/check-ins/{appointmentId}
     *
     * 设计说明:
     *   签到操作只能由患者本人完成（通过患者端自助签到）。
     *   护士不能代替患者签到，保证签到行为的真实性和可追溯性。
     *
     * 响应: ActionResult.fail
     *   固定返回提示，引导由患者完成签到
     */
    @PostMapping("/check-ins/{appointmentId}")
    @Transactional
    public ActionResult checkIn(@PathVariable Long appointmentId, HttpSession session) {
        return ActionResult.fail("签到需要由患者本人在预约管理中完成");
    }

    /**
     * 开始就诊（护士叫号）
     * PUT /api/nurse/check-ins/{appointmentId}/start
     *
     * 权限: 需要护士登录，且只能操作本人所负责医生的预约
     *
     * 路径参数:
     *   - appointmentId: 预约记录ID
     *
     * 业务流程:
     *   1. 校验预约是否存在
     *   2. 校验该预约的医生是否分配给当前护士（requireAssignedDoctor）
     *   3. 校验预约状态为"已签到"（只有签到后才能开始就诊）
     *   4. 校验该医生当前没有其他"就诊中"的患者（一医一患原则）
     *   5. 将预约状态更新为"就诊中"
     *   6. 将签到记录状态更新为"就诊中"
     *
     * 响应: ActionResult
     *   成功时返回 "已开始就诊"
     *   失败时返回具体原因（如医生已有就诊中患者、预约未签到等）
     */
    @PutMapping("/check-ins/{appointmentId}/start")
    @Transactional
    public ActionResult startConsultation(@PathVariable Long appointmentId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        ActionResult accessDenied = requireAssignedDoctor(nurseId, appointment.getDoctorId());
        if (accessDenied != null) return accessDenied;
        if (!"已签到".equals(appointment.getStatus())) {
            return ActionResult.fail("只有已签到预约可以开始就诊");
        }
        if (appointmentMapper.countOtherInConsultation(appointment.getDoctorId(), appointmentId) > 0) {
            return ActionResult.fail("该医生当前已有正在就诊患者，请先完成当前就诊后再安排下一位");
        }
        CheckInRecord record = checkInRecordMapper.getByAppointmentId(appointmentId);
        if (record == null) return ActionResult.fail("请先完成签到");
        appointmentMapper.updateStatus(appointmentId, "就诊中");
        checkInRecordMapper.updateStatusByAppointmentId(appointmentId, "就诊中");
        return ActionResult.ok("已开始就诊");
    }

    // ==================== 药品订单管理 ====================

    /**
     * 查询护士负责的药品订单列表
     * GET /api/nurse/drug-orders
     *
     * 权限: 需要护士登录
     *
     * 请求参数:
     *   - patientName (可选): 按患者姓名模糊搜索
     *   - date (可选): 按日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   1. 若传入patientName，按姓名模糊搜索
     *   2. 否则查询分配给该护士的所有药品订单
     *   3. 若传入date，进一步按日期过滤
     *
     * 响应: ActionResult
     *   payload 包含 orders 列表
     */
    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String patientName,
                                      @RequestParam(required = false) String date,
                                      HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        List<MedicationOrder> orders = isBlank(patientName)
                ? medicationOrderMapper.getOrderByNurseId(nurseId)
                : medicationOrderMapper.getOrderByNurseIdAndName(nurseId, patientName.trim());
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
     * GET /api/nurse/drug-orders/{orderId}
     *
     * 权限: 需要护士登录，且只能查看分配给自己的订单
     *
     * 路径参数:
     *   - orderId: 药品订单ID
     *
     * 业务流程:
     *   1. 校验订单是否分配给当前护士
     *   2. 查询订单主记录和所有药品明细
     *
     * 响应: ActionResult
     *   payload 包含:
     *     - order: 订单基本信息
     *     - details: 订单明细列表（药品名称、数量、剂量等）
     */
    @GetMapping("/drug-orders/{orderId}")
    public ActionResult getDrugOrderDetail(@PathVariable Long orderId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (medicationOrderMapper.countOrderAssignedToNurse(orderId, nurseId) <= 0) {
            return ActionResult.fail("无权查看该药品订单");
        }
        MedicationOrder order = medicationOrderMapper.getOrderDetailById(orderId);
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(orderId);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    /**
     * 护士确认患者取药
     * PUT /api/nurse/drug-orders/{orderId}/pickup
     *
     * 权限: 需要护士登录，且只能确认分配给自己的订单
     *
     * 路径参数:
     *   - orderId: 药品订单ID
     *
     * 业务流程:
     *   1. 校验订单是否分配给当前护士
     *   2. 校验订单状态为"待取药"（只有待取药订单可以确认）
     *   3. 校验订单未被取药（防止重复确认）
     *   4. 更新订单状态为"已完成"，取药状态为"已取药"
     *   5. 记录取药确认时间和确认护士ID
     *
     * 设计说明:
     *   药品发放必须由护士确认，确保药品正确发放到患者手中。
     *   这是医疗安全的重要环节，不能由患者自行完成。
     *
     * 响应: ActionResult
     *   payload 包含:
     *     - orderStatus: "已完成"
     *     - pickupStatus: "已取药"
     */
    @PutMapping("/drug-orders/{orderId}/pickup")
    public ActionResult confirmPickup(@PathVariable Long orderId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (medicationOrderMapper.countOrderAssignedToNurse(orderId, nurseId) <= 0) {
            return ActionResult.fail("无权确认该药品订单");
        }
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        if ("已完成".equals(order.getStatus()) || "已取药".equals(order.getPickupStatus())) {
            return ActionResult.fail("该订单已取药");
        }
        if (!"待取药".equals(order.getStatus())) {
            return ActionResult.fail("只有待取药订单可以确认取药");
        }
        medicationOrderMapper.updatePickupByNurse(orderId, "已完成", "已取药", nurseId, LocalDateTime.now());
        return ActionResult.ok("取药确认成功", Map.of("orderStatus", "已完成", "pickupStatus", "已取药"));
    }

    // ==================== 住院管理 ====================

    /**
     * 查询护士负责的住院患者列表
     * GET /api/nurse/inpatients
     *
     * 权限: 需要护士登录
     *
     * 请求参数:
     *   - status (可选): 按状态过滤（"全部"表示不过滤）
     *   - admissionDate (可选): 按入院日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   查询分配给当前护士的所有住院记录，支持状态和日期筛选
     *
     * 响应: ActionResult
     *   payload 包含 inpatients 列表
     */
    @GetMapping("/inpatients")
    public ActionResult getInpatients(@RequestParam(required = false) String status,
                                      @RequestParam(required = false) String admissionDate,
                                      HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        LocalDate queryDate = parseOptionalDate(admissionDate);
        if (!isBlank(admissionDate) && queryDate == null) return ActionResult.fail("日期格式错误");
        List<AdmissionRecord> inpatients = admissionRecordMapper.getAdmissionsByNurseId(
                nurseId,
                normalizeStatus(status),
                queryDate == null ? null : queryDate.toString()
        );
        return ActionResult.ok("ok", Map.of("inpatients", inpatients));
    }

    // ==================== 护理记录管理 ====================

    /**
     * 查询护理记录列表
     * GET /api/nurse/nursing-records
     *
     * 权限: 需要护士登录，且只能查看负责的住院患者的护理记录
     *
     * 请求参数:
     *   - admissionId: 住院记录ID（必填）
     *   - date (可选): 按日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   1. 校验护士是否有权访问该住院记录
     *   2. 查询该住院记录的所有护理记录
     *   3. 若传入date，按护理时间进一步过滤
     *
     * 响应: ActionResult
     *   payload 包含 records 列表，每条记录包含护理时间、生命体征、护理内容等
     */
    @GetMapping("/nursing-records")
    public ActionResult getNursingRecords(@RequestParam Long admissionId,
                                          @RequestParam(required = false) String date,
                                          HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (!hasAdmissionAccess(nurseId, admissionId)) return ActionResult.fail("无权查看该住院护理记录");
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        List<NursingRecord> records = nursingRecordMapper.getByAdmissionId(admissionId);
        if (queryDate != null) {
            records = records.stream()
                    .filter(record -> isSameDate(record.getCareTime(), queryDate))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("records", records));
    }

    /**
     * 创建护理记录
     * POST /api/nurse/nursing-records
     *
     * 权限: 需要护士登录，且只能为负责的住院患者创建护理记录
     *
     * 请求体 (JSON):
     *   - admissionId: 住院记录ID（必填）
     *   - vitalSigns: 生命体征数据（如体温、血压、心率等）
     *   - content: 护理内容描述（必填）
     *
     * 业务流程:
     *   1. 校验护士是否有权访问该住院记录
     *   2. 校验住院记录是否存在
     *   3. 校验患者未出院（已出院患者不能新增护理记录）
     *   4. 创建护理记录，自动设置:
     *      - nurseId: 当前护士ID
     *      - patientId: 从住院记录中获取
     *      - careTime: 当前时间
     *   5. 护理记录内容不能为空
     *
     * 响应: ActionResult
     *   payload 包含 record 对象
     */
    @PostMapping("/nursing-records")
    public ActionResult createNursingRecord(@RequestBody Map<String, Object> body, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Long admissionId = parseLong(body.get("admissionId"));
        if (admissionId == null) return ActionResult.fail("请选择住院记录");
        if (!hasAdmissionAccess(nurseId, admissionId)) return ActionResult.fail("无权记录该患者护理信息");
        AdmissionRecord admission = admissionRecordMapper.getAdmissionDetailById(admissionId);
        if (admission == null) return ActionResult.fail("住院记录不存在");
        if (admission.getDischargeDate() != null || "已出院".equals(admission.getStatus())) {
            return ActionResult.fail("患者已出院，护理记录只允许查看，不能继续新增");
        }
        String content = asString(body.get("content"));
        if (isBlank(content)) return ActionResult.fail("护理内容不能为空");

        NursingRecord record = new NursingRecord();
        record.setAdmissionId(admissionId);
        record.setNurseId(nurseId);
        record.setPatientId(admission.getPatientId());
        record.setCareTime(LocalDateTime.now());
        record.setVitalSigns(asString(body.get("vitalSigns")));
        record.setContent(content.trim());
        nursingRecordMapper.insert(record);
        return ActionResult.ok("护理记录已保存", Map.of("record", record));
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 从HttpSession中提取当前登录护士的ID
     *
     * 优先从专门的 nurseUserId 属性获取，若不存在则根据 role 属性判断。
     * 这种双重校验确保在不同登录流程下都能正确识别护士身份。
     */
    private Long getNurseId(HttpSession session) {
        Long nurseId = (Long) session.getAttribute("nurseUserId");
        if (nurseId != null) return nurseId;
        return "nurse".equals(session.getAttribute("role")) ? (Long) session.getAttribute("userId") : null;
    }

    /**
     * 为护士对象附加登录账号信息和关联医生信息
     *
     * 附加字段:
     *   - accountId, username, loginStatus（来自NurseAccount表）
     *   - doctorIds, doctorNames（来自DoctorNurseRelation表）
     */
    private void attachAccountAndDoctors(Nurse nurse) {
        NurseAccount account = nurseAccountMapper.getByNurseId(nurse.getNurseId());
        if (account != null) {
            nurse.setAccountId(account.getAccountId());
            nurse.setUsername(account.getUsername());
            nurse.setLoginStatus(account.getLoginStatus());
        }
        nurse.setDoctorIds(doctorNurseRelationMapper.getDoctorIdsByNurseId(nurse.getNurseId()));
        nurse.setDoctorNames(doctorNurseRelationMapper.getDoctorNamesByNurseId(nurse.getNurseId()));
    }

    /**
     * 校验护士是否有权操作指定医生的预约
     *
     * 通过DoctorNurseRelation表查询护士和医生的分配关系，
     * 只有分配给该护士的医生，护士才能为其管理预约队列。
     *
     * @return 无权限时返回ActionFail，有权时返回null
     */
    private ActionResult requireAssignedDoctor(Long nurseId, Long doctorId) {
        return doctorNurseRelationMapper.countByDoctorAndNurse(doctorId, nurseId) > 0
                ? null
                : ActionResult.fail("该医生未分配给当前护士");
    }

    /**
     * 校验护士是否有权访问指定住院记录
     *
     * 两层校验:
     *   1. 先在AdmissionNurseRelation表中查找直接的分配关系
     *   2. 若未找到，再遍历护士负责的所有住院记录进行匹配
     */
    private boolean hasAdmissionAccess(Long nurseId, Long admissionId) {
        if (admissionNurseRelationMapper.countByAdmissionAndNurse(admissionId, nurseId) > 0) {
            return true;
        }
        return admissionRecordMapper.getAdmissionsByNurseId(nurseId, null, null).stream()
                .anyMatch(item -> Objects.equals(item.getAdmissionId(), admissionId));
    }

    /**
     * 规范化状态参数
     * 若传入"全部"或空字符串，统一返回null表示不过滤
     */
    private String normalizeStatus(String status) {
        if (isBlank(status) || "全部".equals(status)) return null;
        return status.trim();
    }

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private LocalDate parseOptionalDate(String value) {
        if (isBlank(value)) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private boolean isSameDate(LocalDateTime value, LocalDate date) {
        return value != null && value.toLocalDate().equals(date);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
