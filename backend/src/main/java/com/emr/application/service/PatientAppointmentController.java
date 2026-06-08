package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 患者预约控制类 —— 应用层服务，为患者端提供完整的预约管理功能。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），服务于患者端的预约界面
 * - 协调科室查询、医生查询、预约创建/取消/删除/签到的全业务流程
 * - 管理预约状态机（待就诊 → 已签到 → 就诊中 → 住院中 → 已完成 / 已取消）
 * - 维护医生每日预约上限的业务约束
 *
 * 核心业务能力：
 * - createAppointment：创建预约（含多重校验）
 * - selfCheckIn：患者自主签到
 * - cancelAppointmentById：取消预约
 * - deleteAppointmentById：删除已取消的预约记录
 * - getDepartmentList / getDoctorsByDeptId：科室和医生查询
 *
 * 涉及文档：任务书预约/取消预约顺序图与活动图
 *
 * 主要方法: createAppointment（创建预约）、selfCheckIn（签到）、
 *           cancelAppointmentById（取消预约）、deleteAppointmentById（删除记录）、
 *           getDepartmentList（科室列表）、getDoctorsByDeptId（科室医生列表）、
 *           getAppointmentByPatientId（患者预约列表）、updateStatus（状态更新）
 */
@Service
@RequiredArgsConstructor
public class PatientAppointmentController {

    /** 医生每日最大接诊人数限制 */
    private static final int DOCTOR_DAILY_LIMIT = 20;

    /** 科室数据访问 */
    private final DepartmentMapper departmentMapper;
    /** 医生基础信息数据访问 */
    private final DoctorMapper doctorMapper;
    /** 医生账户数据访问 */
    private final DoctorAccountMapper doctorAccountMapper;
    /** 预约数据访问 */
    private final AppointmentMapper appointmentMapper;
    /** 医生-护士关联数据访问 */
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    /** 签到记录数据访问 */
    private final CheckInRecordMapper checkInRecordMapper;
    /** 诊疗记录数据访问 */
    private final MedicalRecordMapper medicalRecordMapper;
    /** 药品订单数据访问 */
    private final MedicationOrderMapper medicationOrderMapper;
    /** 住院记录数据访问 */
    private final AdmissionRecordMapper admissionRecordMapper;

    /**
     * 创建预约 —— 患者选择科室、医生、预约时间后创建一条新的预约记录。
     *
     * 业务场景：患者通过前端界面选择科室→选择医生→选择时间，提交预约。
     *
     * 校验规则（按执行顺序，任一不通过即拒绝）：
     * 1. 参数完整性：patientId、doctorId、departmentId、appointmentDate 均不可为空
     * 2. 时间有效性：不能预约过去的时间点
     * 3. 科室存在性：departmentId 对应的科室必须存在
     * 4. 医生存在性及活跃性：医生必须存在且账户未被注销
     * 5. 科室匹配性：医生必须归属于所选科室
     * 6. 护士配置：医生必须有且仅有一位活跃负责护士（签名必需）
     * 7. 重复预约限制：同一患者不能在同一天预约同一医生两次
     * 8. 每日接诊上限：医生当天预约数不能超过 DOCTOR_DAILY_LIMIT（20人）
     *
     * @param patientId       患者ID
     * @param doctorId        目标医生ID
     * @param departmentId    科室ID
     * @param appointmentDate 预约日期时间
     * @return ActionResult
     *         - 成功：data 中包含 "appointmentId"（新预约的ID），状态自动设为"待就诊"
     *         - 失败：message 中给出具体不通过的校验项和原因
     *
     * 事务说明：@Transactional 确保预约记录插入的原子性
     *
     * 关键决策点：
     * - DOCTOR_DAILY_LIMIT = 20，限制每个医生每天的接诊量，防止医生过劳
     * - 护士配置检查 countActiveNursesByDoctorId != 1（必须有且仅有一位），
     *   确保护士签到流程可以正常进行
     */
    @Transactional
    public ActionResult createAppointment(Long patientId, Long doctorId, Long departmentId,
                                           LocalDateTime appointmentDate) {
        // === 校验1：参数完整性 ===
        if (patientId == null || doctorId == null || departmentId == null || appointmentDate == null) {
            return ActionResult.fail("预约信息不完整");
        }
        // === 校验2：不能预约过去的时间 ===
        if (appointmentDate.isBefore(LocalDateTime.now())) {
            return ActionResult.fail("不能预约过去的时间");
        }

        // === 校验3：科室存在性 ===
        Department department = departmentMapper.selectById(departmentId);
        if (department == null) return ActionResult.fail("科室不存在");
        // === 校验4：医生存在性及账户活跃性 ===
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");
        if (doctorAccountMapper.getByDoctorId(doctorId) == null) {
            return ActionResult.fail("该医生账号已注销，不能预约");
        }
        // === 校验5：科室匹配性 ===
        if (!departmentId.equals(doctor.getDepartmentId())) {
            return ActionResult.fail("所选医生不属于该科室");
        }
        // === 校验6：护士配置（必须有且仅有1位活跃护士）===
        if (doctorNurseRelationMapper.countActiveNursesByDoctorId(doctorId) != 1) {
            return ActionResult.fail("医生负责护士配置异常，请联系管理员");
        }

        // === 校验7：同一天不能重复预约同一医生 ===
        String dateStr = appointmentDate.toLocalDate().toString();
        if (appointmentMapper.countPatientDoctorSameDay(doctorId, patientId, dateStr) > 0) {
            return ActionResult.fail("您已预约过该医生的此日期");
        }
        // === 校验8：医生每日接诊上限 ===
        if (appointmentMapper.countDoctorDailyAppointments(doctorId, dateStr) >= DOCTOR_DAILY_LIMIT) {
            return ActionResult.fail("该医生该日预约已满");
        }

        // === 全部校验通过，创建预约 ===
        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setDoctorId(doctorId);
        appointment.setDepartmentId(departmentId);
        appointment.setAppointmentDate(appointmentDate);
        appointment.setStatus("待就诊");  // 初始状态：等待就诊日到来
        appointmentMapper.insert(appointment);

        return ActionResult.ok("预约成功", Map.of("appointmentId", appointment.getAppointmentId()));
    }

    /**
     * 患者自主签到 —— 就诊当天患者在系统中完成签到，进入排队队列。
     *
     * 业务场景：患者到达医院后在系统中自助签到，系统自动为其分配护士和就诊序号。
     *
     * 业务流程：
     * 1. 参数完整性校验
     * 2. 预约存在性和归属校验（非本人的预约不可签到）
     * 3. 日期校验：只能为当天的预约签到
     * 4. 重复签到校验：如果已签到，直接返回已有签到记录
     * 5. 预约状态校验：只有"待就诊"可以签到
     * 6. 护士分配：根据预约医生的负责护士自动分配
     * 7. 序号生成：根据当天该护士的签到队列，自动生成序号（seqNo + 1）
     * 8. 创建签到记录并更新预约状态为"已签到"
     *
     * @param patientId     患者ID
     * @param appointmentId 预约ID
     * @return ActionResult
     *         - 成功：data 中包含 "checkIn"（签到记录对象）
     *         - 失败：具体失败原因
     *
     * 关键决策点：
     * - 日期严格匹配：只能用当天的预约签到，防止提前签到或过期签到
     * - 护士自动分配：根据 doctor_nurse_relation 确定唯一负责护士，无需患者选择
     * - 序号递增策略：同一护士当天每签到一个患者序号+1，形成就诊排队顺序
     */
    @Transactional
    public ActionResult selfCheckIn(Long patientId, Long appointmentId) {
        // === 第一步：参数完整性 ===
        if (patientId == null || appointmentId == null) {
            return ActionResult.fail("签到信息不完整");
        }
        // === 第二步：预约存在性和归属校验 ===
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权签到此预约");
        // === 第三步：日期校验 ===
        if (appointment.getAppointmentDate() == null
                || !LocalDate.now().equals(appointment.getAppointmentDate().toLocalDate())) {
            return ActionResult.fail("只能为当天预约签到");
        }
        // === 第四步：重复签到检查 ===
        CheckInRecord existing = checkInRecordMapper.getByAppointmentId(appointmentId);
        if (existing != null) {
            return ActionResult.ok("该预约已签到", Map.of("checkIn", existing));
        }
        // === 第五步：预约状态校验 ===
        if (!"待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("只有待就诊预约可以签到");
        }

        // === 第六步：护士分配 ===
        List<Long> nurseIds = doctorNurseRelationMapper.getActiveNurseIdsByDoctorId(appointment.getDoctorId());
        if (nurseIds.size() != 1) {
            return ActionResult.fail("医生负责护士配置异常，请联系管理员");
        }

        // === 第七步：序号生成 ===
        LocalDate today = LocalDate.now();
        Long nurseId = nurseIds.get(0);
        // 查询该护士今天的最大序号，新序号 = 最大序号 + 1
        int sequenceNo = checkInRecordMapper.getMaxSequenceNoByNurseId(nurseId, today) + 1;
        // === 第八步：创建签到记录 ===
        CheckInRecord record = new CheckInRecord();
        record.setAppointmentId(appointmentId);
        record.setPatientId(appointment.getPatientId());
        record.setDoctorId(appointment.getDoctorId());
        record.setNurseId(nurseId);
        record.setCheckInDate(today);
        record.setSequenceNo(sequenceNo);
        record.setCheckInTime(LocalDateTime.now());
        record.setStatus("已签到");
        checkInRecordMapper.insert(record);
        // 更新预约状态
        appointmentMapper.updateStatus(appointmentId, "已签到");
        return ActionResult.ok("签到成功", Map.of("checkIn", record));
    }

    /**
     * 取消预约 —— 患者取消一条尚未就诊的预约。
     *
     * 业务场景：患者因故不能按时就诊，提前取消预约。
     *
     * 取消条件：
     * 1. 预约必须存在且属于当前患者
     * 2. 预约状态必须为"待就诊"（已签到/已完成/已取消的都不行）
     * 3. 预约日期不能是过去的日期（逾期自动作废，不允许手动取消）
     *
     * @param appointmentId 预约ID
     * @param patientId     患者ID（用于权限校验）
     * @return ActionResult
     *         - 成功："预约已取消"，预约状态更新为"已取消"
     *         - 失败：具体原因
     *
     * 与 deleteAppointmentById 的区别：
     * - cancel 只改变状态为"已取消"，记录保留在数据库中
     * - delete 物理删除记录，仅在状态为"已取消"后方可执行
     */
    @Transactional
    public ActionResult cancelAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        // 权限校验：只能取消自己的预约
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权取消此预约");
        // 状态校验：只有"待就诊"状态可以取消
        if (!"待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("只有待就诊预约可以取消");
        }
        // 日期校验：已过就诊日期的不允许取消（应视为逾期而非取消）
        if (appointment.getAppointmentDate() != null
                && appointment.getAppointmentDate().toLocalDate().isBefore(LocalDate.now())) {
            return ActionResult.fail("已过就诊日期，不能取消预约");
        }

        updateStatus(appointmentId, "已取消");
        return ActionResult.ok("预约已取消");
    }

    /**
     * 删除预约记录 —— 物理删除一条已取消的预约记录及其外键关联。
     *
     * 业务场景：患者希望彻底清除已取消的预约记录。
     *
     * 删除前置条件：
     * 1. 预约必须存在且属于当前患者
     * 2. 预约状态不能为"待就诊"（必须先取消才能删除）
     *
     * 删除前的关联清理：
     * - 清除 medication_order 表中该预约的 appointment_id（防止外键约束）
     * - 清除 medical_record 表中该预约的 appointment_id
     * - 清除 admission_record 表中该预约的 appointment_id
     *
     * @param appointmentId 预约ID
     * @param patientId     患者ID
     * @return ActionResult
     *         - 成功："预约记录已删除"
     *         - 失败：预约不存在、无权删除、请先取消等
     *
     * 关键决策点：
     * - 物理删除前先清除关联表的外键引用，避免数据库外键约束报错
     * - "待就诊"状态不可直接删除，必须经过"取消"状态，形成业务闭环
     */
    @Transactional
    public ActionResult deleteAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权删除此预约");
        // 状态校验：待就诊必须先取消
        if ("待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("请先取消预约，再删除记录");
        }
        // 清除关联表的外键引用
        medicationOrderMapper.clearAppointmentId(appointmentId);
        medicalRecordMapper.clearAppointmentId(appointmentId);
        admissionRecordMapper.clearAppointmentId(appointmentId);
        // 物理删除
        appointmentMapper.deleteById(appointmentId);
        return ActionResult.ok("预约记录已删除");
    }

    /**
     * 获取全部科室列表 —— 供患者选择科室时使用。
     *
     * @return List<Department> 全部科室列表
     */
    public List<Department> getDepartmentList() {
        return departmentMapper.selectList(null);
    }

    /**
     * 按科室ID获取医生列表 —— 患者选择科室后列出该科室的全部医生。
     *
     * @param departmentId 科室ID
     * @return List<Doctor> 该科室下的医生列表
     */
    public List<Doctor> getDoctorsByDeptId(Long departmentId) {
        return doctorMapper.getDoctorsByDeptId(departmentId);
    }

    /**
     * 按患者ID获取预约列表 —— 查看患者本人的全部预约记录。
     *
     * @param patientId 患者ID
     * @return List<Appointment> 该患者的全部预约列表
     */
    public List<Appointment> getAppointmentByPatientId(Long patientId) {
        return appointmentMapper.getAppointmentByPatientId(patientId);
    }

    /**
     * 更新预约状态 —— 直接设置预约的状态字段。
     *
     * 此为底层状态更新方法，被 cancelAppointmentById、selfCheckIn 等高级方法调用。
     *
     * @param appointmentId 预约ID
     * @param status        目标状态值（如 "已取消"、"已签到"）
     */
    public void updateStatus(Long appointmentId, String status) {
        appointmentMapper.updateStatus(appointmentId, status);
    }
}
