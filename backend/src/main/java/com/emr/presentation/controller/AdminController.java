package com.emr.presentation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdminAccount;
import com.emr.domain.entity.AdmissionNurseRelation;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.domain.entity.DoctorNurseRelation;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.Nurse;
import com.emr.domain.entity.NurseAccount;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.domain.entity.Pharmacy;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.AdminAccountMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NurseAccountMapper;
import com.emr.infrastructure.mapper.NurseMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PatientAccountMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import com.emr.infrastructure.mapper.PharmacyMapper;
import com.emr.infrastructure.mapper.WardMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * REST API - 系统管理员业务控制器
 *
 * 本控制器负责管理员角色的全部系统管理操作，是功能最全面的控制器。
 * 包含以下管理模块:
 *
 * 1. 系统概览: 查询各类数据统计汇总
 * 2. 科室管理: 增删改查科室信息
 * 3. 预约管理: 查看和取消预约
 * 4. 医生管理: 增删改查医生及关联账号，分配负责护士，重置密码
 * 5. 护士管理: 增删改查护士及关联账号，分配负责医生，重置密码
 * 6. 患者管理: 查看患者列表（增删改权限受限，保护患者隐私）
 * 7. 药品管理: 增删改查药品信息（库存、价格、规格）
 * 8. 病房管理: 增删改查病房信息（类型、床位、费用）
 * 9. 药房管理: 增删改查药房信息
 *
 * 请求基础路径: /api/admin
 * 所有接口需要管理员角色登录后才能访问，通过HttpSession中的adminUserId进行身份识别
 *
 * 设计原则:
 *   - 管理员不能直接新增/修改/删除患者账号，保护患者数据自主权
 *   - 医生账号格式: dc + 6位数字（如 dc000001）
 *   - 护士账号格式: nur + 6位数字（如 nur000001）
 *   - 患者账号格式: p + 6位数字（如 p000001）
 *   - 每个医生必须且只能分配一名同科室的负责护士
 *   - 删除操作受数据完整性约束，有关联业务数据时禁止删除
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminAccountMapper adminAccountMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final DoctorAccountMapper doctorAccountMapper;
    private final NurseMapper nurseMapper;
    private final NurseAccountMapper nurseAccountMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final PatientMapper patientMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final DrugMapper drugMapper;
    private final WardMapper wardMapper;
    private final PharmacyMapper pharmacyMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final NursingRecordMapper nursingRecordMapper;
    private final OrderDetailMapper orderDetailMapper;

    // ==================== 系统概览 ====================

    /**
     * 查询系统概览统计数据
     * GET /api/admin/summary
     *
     * 权限: 需要管理员登录
     *
     * 业务流程:
     *   统计系统中各类数据的数量，用于管理后台仪表盘展示。
     *   统计项包括:
     *     - 管理员数、科室数、医生数、护士数、患者数
     *     - 药品数、病房数、药房数
     *     - 预约总数、待就诊预约数
     *     - 病历总数、药品订单总数
     *     - 库存不足药品数（库存 <= 80）
     *     - 可用床位总数
     *
     * 响应: ActionResult
     *   payload 包含 summary Map，键为统计项名称，值为统计数据
     */
    @GetMapping("/summary")
    public ActionResult getSummary(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;

        long availableBeds = wardMapper.selectList(null).stream()
                .map(Ward::getAvailableBeds)
                .filter(value -> value != null)
                .mapToLong(Integer::longValue)
                .sum();
        Map<String, Object> summary = new HashMap<>();
        summary.put("adminCount", adminAccountMapper.selectCount(null));
        summary.put("departmentCount", departmentMapper.selectCount(null));
        summary.put("doctorCount", doctorMapper.selectCount(null));
        summary.put("nurseCount", nurseMapper.selectCount(null));
        summary.put("patientCount", patientMapper.selectCount(null));
        summary.put("drugCount", drugMapper.selectCount(null));
        summary.put("wardCount", wardMapper.selectCount(null));
        summary.put("pharmacyCount", pharmacyMapper.selectCount(null));
        summary.put("appointmentCount", appointmentMapper.selectCount(null));
        summary.put("pendingAppointmentCount", appointmentMapper.selectCount(new QueryWrapper<Appointment>().eq("status", "待就诊")));
        summary.put("medicalRecordCount", medicalRecordMapper.selectCount(null));
        summary.put("medicationOrderCount", medicationOrderMapper.selectCount(null));
        summary.put("lowStockDrugCount", drugMapper.selectCount(new QueryWrapper<Drug>().le("stock", 80)));
        summary.put("availableBedCount", availableBeds);
        return ActionResult.ok("ok", Map.of("summary", summary));
    }

    // ==================== 科室管理 ====================

    /**
     * 查询科室列表
     * GET /api/admin/departments
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配科室名称(name)、位置(location)、联系方式(contact)
     *
     * 响应: ActionResult
     *   payload 包含 departments 列表
     */
    @GetMapping("/departments")
    public ActionResult getDepartments(@RequestParam(required = false) String q, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Department> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("location", keyword)
                    .or().like("contact", keyword));
        }
        return ActionResult.ok("ok", Map.of("departments", departmentMapper.selectList(wrapper)));
    }

    /**
     * 新增科室
     * POST /api/admin/departments
     *
     * 权限: 需要管理员登录
     *
     * 请求体 (JSON):
     *   - name: 科室名称（必填，不可重复）
     *   - location: 科室位置
     *   - contact: 科室联系方式
     *
     * 业务流程:
     *   1. 校验科室名称不为空
     *   2. 校验科室名称不重复
     *   3. 创建科室记录
     *
     * 响应: ActionResult
     *   payload 包含 department 对象
     */
    @PostMapping("/departments")
    public ActionResult createDepartment(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Department department = buildDepartment(body);
        if (isBlank(department.getName())) return ActionResult.fail("科室名称不能为空");
        if (departmentMapper.selectCount(new QueryWrapper<Department>().eq("name", department.getName())) > 0) {
            return ActionResult.fail("科室名称已存在");
        }
        departmentMapper.insert(department);
        return ActionResult.ok("科室已新增", Map.of("department", department));
    }

    /**
     * 修改科室信息
     * PUT /api/admin/departments/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 科室ID
     *
     * 请求体 (JSON):
     *   - name: 科室名称（修改时也需校验唯一性，排除自身）
     *   - location: 科室位置
     *   - contact: 科室联系方式
     *
     * 响应: ActionResult
     */
    @PutMapping("/departments/{id}")
    public ActionResult updateDepartment(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                         HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Department department = buildDepartment(body);
        department.setDepartmentId(id);
        if (!isBlank(department.getName())
                && departmentMapper.selectCount(new QueryWrapper<Department>()
                .eq("name", department.getName()).ne("department_id", id)) > 0) {
            return ActionResult.fail("科室名称已存在");
        }
        return mutationResult(departmentMapper.updateById(department), "科室已更新", "科室不存在或未变更");
    }

    /**
     * 删除科室
     * DELETE /api/admin/departments/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 科室ID
     *
     * 业务约束:
     *   - 该科室下有医生时不可删除
     *   - 该科室下有护士时不可删除
     *   必须先迁移或删除科室下的人员才能删除科室
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/departments/{id}")
    public ActionResult deleteDepartment(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (doctorMapper.selectCount(new QueryWrapper<Doctor>().eq("department_id", id)) > 0) {
            return ActionResult.fail("该科室下仍有医生，不能删除");
        }
        if (nurseMapper.selectCount(new QueryWrapper<Nurse>().eq("department_id", id)) > 0) {
            return ActionResult.fail("该科室下仍有护士，不能删除");
        }
        return deleteResult(() -> departmentMapper.deleteById(id), "科室已删除");
    }

    // ==================== 预约管理 ====================

    /**
     * 查询预约列表
     * GET /api/admin/appointments
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配患者姓名、医生姓名、科室名称、科室位置
     *   - status (可选): 按状态过滤（如"待就诊"、"已签到"、"就诊中"、"已完成"、"已取消"等）
     *   - departmentId (可选): 按科室过滤
     *   - date (可选): 按日期过滤（格式: yyyy-MM-dd）
     *
     * 业务流程:
     *   1. 根据筛选条件查询预约列表
     *   2. 附加患者姓名、医生姓名、科室名称等显示信息
     *   3. 若传入关键词，在内存中进一步筛选匹配
     *   4. 按预约时间降序排列（最新的在前）
     *
     * 响应: ActionResult
     *   payload 包含 appointments 列表
     */
    @GetMapping("/appointments")
    public ActionResult getAppointments(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) Long departmentId,
                                        @RequestParam(required = false) String date,
                                        HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Appointment> wrapper = new QueryWrapper<>();
        if (!isBlank(status)) wrapper.eq("status", status);
        if (departmentId != null) wrapper.eq("department_id", departmentId);
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        if (queryDate != null) wrapper.apply("DATE(appointment_date) = {0}", queryDate.toString());
        List<Appointment> appointments = appointmentMapper.selectList(wrapper);
        attachAppointmentInfo(appointments);
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            appointments = appointments.stream()
                    .filter(appointment -> containsKeyword(appointment.getPatientName(), keyword)
                            || containsKeyword(appointment.getDoctorName(), keyword)
                            || containsKeyword(appointment.getDepartmentName(), keyword)
                            || containsKeyword(appointment.getDepartmentLocation(), keyword))
                    .toList();
        }
        appointments = appointments.stream()
                .sorted(Comparator.comparing(Appointment::getAppointmentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    /**
     * 管理员取消预约
     * PUT /api/admin/appointments/{id}/cancel
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 预约记录ID
     *
     * 业务约束:
     *   已完成或已出院的预约（已产生后续业务）不可取消，
     *   防止破坏业务数据的完整性。
     *
     * 响应: ActionResult
     */
    @PutMapping("/appointments/{id}/cancel")
    public ActionResult cancelAppointment(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if ("已完成".equals(appointment.getStatus()) || "已出院".equals(appointment.getStatus())) {
            return ActionResult.fail("该预约已产生后续业务，不能取消");
        }
        appointmentMapper.updateStatus(id, "已取消");
        return ActionResult.ok("预约已取消");
    }

    // ==================== 医生管理 ====================

    /**
     * 查询医生列表
     * GET /api/admin/doctors
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配医生姓名(name)、联系方式(contact)、身份证号(id_card)
     *   - departmentId (可选): 按科室过滤
     *   - gender (可选): 按性别过滤
     *   - loginStatus (可选): 按登录状态过滤（如"未登录"、"在线"）
     *
     * 业务流程:
     *   1. 根据筛选条件查询医生列表
     *   2. 附加科室名称、登录账号信息（用户名、登录状态）
     *   3. 附加关联的护士列表
     *
     * 响应: ActionResult
     *   payload 包含 doctors 列表
     */
    @GetMapping("/doctors")
    public ActionResult getDoctors(@RequestParam(required = false) String q,
                                   @RequestParam(required = false) Long departmentId,
                                   @RequestParam(required = false) String gender,
                                   @RequestParam(required = false) String loginStatus,
                                   HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Doctor> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("contact", keyword)
                    .or().like("id_card", keyword));
        }
        if (departmentId != null) wrapper.eq("department_id", departmentId);
        if (!isBlank(gender)) wrapper.eq("gender", gender);
        List<Doctor> doctors = doctorMapper.selectList(wrapper);
        attachDepartmentNames(doctors);
        attachDoctorAccounts(doctors);
        attachDoctorNurses(doctors);
        String status = asString(loginStatus);
        if (!isBlank(status)) {
            doctors = doctors.stream()
                    .filter(doctor -> status.equals(doctor.getLoginStatus()))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("doctors", doctors));
    }

    /**
     * 新增医生
     * POST /api/admin/doctors
     *
     * 权限: 需要管理员登录
     *
     * 请求体 (JSON):
     *   - departmentId: 所属科室ID（必填）
     *   - name: 医生姓名（必填）
     *   - age: 年龄（1-120之间）
     *   - gender: 性别
     *   - contact: 联系方式
     *   - idCard: 身份证号（必填，不可重复）
     *   - username (可选): 登录账号（不传则自动生成 dc+6位ID 格式）
     *   - password (可选): 登录密码（不传默认为"123456"）
     *   - nurseIds: 分配的护士ID列表（必须且只能有1个同科室护士）
     *
     * 业务流程:
     *   1. 校验医生信息有效性（姓名、身份证号、科室、年龄）
     *   2. 校验分配的护士（数量和科室匹配）
     *   3. 创建医生记录
     *   4. 创建关联的登录账号（DoctorAccount）
     *   5. 建立医生-护士分配关系
     *   6. 使用@Transactional确保所有操作原子性
     *
     * 响应: ActionResult
     *   payload 包含 doctor 和 account 对象
     */
    @PostMapping("/doctors")
    @Transactional
    public ActionResult createDoctor(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Doctor doctor = buildDoctor(body);
        if (isBlank(doctor.getName())) return ActionResult.fail("医生姓名不能为空");
        ActionResult validation = validateDoctor(doctor, null);
        if (validation != null) return validation;
        List<Long> nurseIds = doctorNurseIds(body);
        ActionResult nurseValidation = validateDoctorNurseAssignment(doctor, nurseIds);
        if (nurseValidation != null) return nurseValidation;
        doctorMapper.insert(doctor);

        DoctorAccount account = new DoctorAccount();
        account.setDoctorId(doctor.getDoctorId());
        account.setUsername(doctorUsername(body, doctor.getDoctorId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
        if (!isDoctorUsername(account.getUsername())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("医生账号必须为dc开头的8位账号，例如dc000001");
        }
        if (doctorAccountMapper.selectCount(new QueryWrapper<DoctorAccount>().eq("username", account.getUsername())) > 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("医生登录账号已存在");
        }
        doctorAccountMapper.insert(account);
        syncDoctorNurses(doctor.getDoctorId(), nurseIds);
        return ActionResult.ok("医生已新增", Map.of("doctor", doctor, "account", account));
    }

    /**
     * 修改医生信息
     * PUT /api/admin/doctors/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 医生ID
     *
     * 业务流程:
     *   同新增医生，但更新已有记录并重新同步护士分配关系
     *   使用@Transactional确保操作原子性
     *
     * 响应: ActionResult
     */
    @PutMapping("/doctors/{id}")
    @Transactional
    public ActionResult updateDoctor(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                     HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Doctor doctor = buildDoctor(body);
        doctor.setDoctorId(id);
        ActionResult validation = validateDoctor(doctor, id);
        if (validation != null) return validation;
        List<Long> nurseIds = doctorNurseIds(body);
        ActionResult nurseValidation = validateDoctorNurseAssignment(doctor, nurseIds);
        if (nurseValidation != null) return nurseValidation;
        int changed = doctorMapper.updateById(doctor);
        if (changed <= 0) return ActionResult.fail("医生不存在或未变更");
        syncDoctorNurses(id, nurseIds);
        return ActionResult.ok("医生已更新");
    }

    /**
     * 重置医生密码
     * PUT /api/admin/doctors/{id}/password
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 医生ID
     *
     * 请求体 (JSON):
     *   - password (可选): 新密码（不传默认为"123456"）
     *
     * 业务流程:
     *   1. 更新医生账号密码
     *   2. 同时将登录状态重置为"未登录"（强制下线，使用新密码重新登录）
     *
     * 响应: ActionResult
     */
    @PutMapping("/doctors/{id}/password")
    public ActionResult resetDoctorPassword(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                            HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        String password = accountPassword(body);
        int changed = doctorAccountMapper.update(null, new UpdateWrapper<DoctorAccount>()
                .eq("doctor_id", id)
                .set("password", password)
                .set("login_status", "未登录"));
        return changed > 0 ? ActionResult.ok("医生账号密码已重置") : ActionResult.fail("医生账号不存在");
    }

    /**
     * 删除医生账号（注销）
     * DELETE /api/admin/doctors/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 医生ID
     *
     * 业务流程:
     *   1. 将医生的待就诊/已签到预约状态更新为"已取消"
     *   2. 删除医生的登录账号
     *   3. 历史诊疗记录和处方记录保留在系统中
     *
     * 使用@Transactional确保操作原子性
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/doctors/{id}")
    @Transactional
    public ActionResult deleteDoctor(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (doctorMapper.selectById(id) == null) return ActionResult.fail("医生不存在");
        appointmentMapper.update(null, new UpdateWrapper<Appointment>()
                .eq("doctor_id", id)
                .in("status", "待就诊", "已签到")
                .set("status", "已取消"));
        int changed = doctorAccountMapper.delete(new QueryWrapper<DoctorAccount>().eq("doctor_id", id));
        return changed > 0
                ? ActionResult.ok("医生账号已注销，历史诊疗记录已保留")
                : ActionResult.ok("医生账号已处于注销状态");
    }

    // ==================== 护士管理 ====================

    /**
     * 查询护士列表
     * GET /api/admin/nurses
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配护士姓名(name)、联系方式(contact)、身份证号(id_card)
     *   - departmentId (可选): 按科室过滤
     *   - gender (可选): 按性别过滤
     *   - loginStatus (可选): 按登录状态过滤
     *
     * 业务流程:
     *   1. 根据筛选条件查询护士列表
     *   2. 附加科室名称、登录账号信息
     *   3. 附加关联的医生列表
     *
     * 响应: ActionResult
     *   payload 包含 nurses 列表
     */
    @GetMapping("/nurses")
    public ActionResult getNurses(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) Long departmentId,
                                  @RequestParam(required = false) String gender,
                                  @RequestParam(required = false) String loginStatus,
                                  HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Nurse> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("contact", keyword)
                    .or().like("id_card", keyword));
        }
        if (departmentId != null) wrapper.eq("department_id", departmentId);
        if (!isBlank(gender)) wrapper.eq("gender", gender);
        List<Nurse> nurses = nurseMapper.selectList(wrapper);
        attachNurseInfo(nurses);
        String status = asString(loginStatus);
        if (!isBlank(status)) {
            nurses = nurses.stream()
                    .filter(nurse -> status.equals(nurse.getLoginStatus()))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("nurses", nurses));
    }

    /**
     * 新增护士
     * POST /api/admin/nurses
     *
     * 权限: 需要管理员登录
     *
     * 请求体 (JSON):
     *   - departmentId: 所属科室ID（必填）
     *   - name: 护士姓名（必填）
     *   - age: 年龄（1-120之间）
     *   - gender: 性别
     *   - contact: 联系方式
     *   - idCard: 身份证号（必填，不可重复）
     *   - username (可选): 登录账号（不传则自动生成 nur+6位ID 格式）
     *   - password (可选): 登录密码（不传默认为"123456"）
     *   - doctorIds: 分配的医生ID列表
     *
     * 业务流程:
     *   1. 校验护士信息有效性
     *   2. 校验分配的医生（科室匹配）
     *   3. 创建护士记录
     *   4. 创建关联的登录账号（NurseAccount）
     *   5. 建立护士-医生分配关系
     *   6. 使用@Transactional确保所有操作原子性
     *
     * 响应: ActionResult
     *   payload 包含 nurse 和 account 对象
     */
    @PostMapping("/nurses")
    @Transactional
    public ActionResult createNurse(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Nurse nurse = buildNurse(body);
        if (isBlank(nurse.getName())) return ActionResult.fail("护士姓名不能为空");
        ActionResult validation = validateNurse(nurse, null);
        if (validation != null) return validation;
        List<Long> doctorIds = nurseDoctorIds(body);
        ActionResult doctorValidation = validateNurseDoctorAssignment(nurse, doctorIds);
        if (doctorValidation != null) return doctorValidation;
        nurseMapper.insert(nurse);

        NurseAccount account = new NurseAccount();
        account.setNurseId(nurse.getNurseId());
        account.setUsername(nurseUsername(body, nurse.getNurseId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
        if (!isNurseUsername(account.getUsername())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("护士账号必须为nur开头的9位账号，例如nur000001");
        }
        if (nurseAccountMapper.selectCount(new QueryWrapper<NurseAccount>().eq("username", account.getUsername())) > 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("护士登录账号已存在");
        }
        nurseAccountMapper.insert(account);
        if (body.containsKey("doctorIds")) {
            syncNurseDoctors(nurse.getNurseId(), doctorIds);
        }
        return ActionResult.ok("护士已新增", Map.of("nurse", nurse, "account", account));
    }

    /**
     * 修改护士信息
     * PUT /api/admin/nurses/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 护士ID
     *
     * 业务流程:
     *   同新增护士，但更新已有记录并重新同步医生分配关系
     *
     * 响应: ActionResult
     */
    @PutMapping("/nurses/{id}")
    @Transactional
    public ActionResult updateNurse(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                    HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Nurse nurse = buildNurse(body);
        nurse.setNurseId(id);
        ActionResult validation = validateNurse(nurse, id);
        if (validation != null) return validation;
        List<Long> doctorIds = nurseDoctorIds(body);
        ActionResult doctorValidation = validateNurseDoctorAssignment(nurse, doctorIds);
        if (doctorValidation != null) return doctorValidation;
        if (nurseMapper.selectById(id) == null) return ActionResult.fail("护士不存在");
        nurseMapper.updateById(nurse);
        if (body.containsKey("doctorIds")) {
            syncNurseDoctors(id, doctorIds);
        }
        return ActionResult.ok("护士已更新");
    }

    /**
     * 重置护士密码
     * PUT /api/admin/nurses/{id}/password
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 护士ID
     *
     * 请求体 (JSON):
     *   - password (可选): 新密码（不传默认为"123456"）
     *
     * 业务流程:
     *   更新密码并强制将登录状态设置为"未登录"
     *
     * 响应: ActionResult
     */
    @PutMapping("/nurses/{id}/password")
    public ActionResult resetNursePassword(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                           HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        String password = accountPassword(body);
        int changed = nurseAccountMapper.update(null, new UpdateWrapper<NurseAccount>()
                .eq("nurse_id", id)
                .set("password", password)
                .set("login_status", "未登录"));
        return changed > 0 ? ActionResult.ok("护士账号密码已重置") : ActionResult.fail("护士账号不存在");
    }

    /**
     * 删除护士账号（注销）
     * DELETE /api/admin/nurses/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 护士ID
     *
     * 业务流程:
     *   删除护士的登录账号，历史护理记录保留在系统中
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/nurses/{id}")
    @Transactional
    public ActionResult deleteNurse(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (nurseMapper.selectById(id) == null) return ActionResult.fail("护士不存在");
        int changed = nurseAccountMapper.delete(new QueryWrapper<NurseAccount>().eq("nurse_id", id));
        return changed > 0
                ? ActionResult.ok("护士账号已注销，历史护理记录已保留")
                : ActionResult.ok("护士账号已处于注销状态");
    }

    // ==================== 患者管理（权限受限） ====================

    /**
     * 查询患者列表
     * GET /api/admin/patients
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配姓名(name)、联系方式(contact)、身份证号(id_card)
     *   - gender (可选): 按性别过滤
     *   - loginStatus (可选): 按登录状态过滤
     *
     * 业务流程:
     *   1. 根据筛选条件查询患者列表
     *   2. 附加登录账号信息
     *
     * 设计说明:
     *   管理员只能查看患者基本信息，不能新增/修改/删除患者数据，
     *   这是出于保护患者隐私和数据自主权的设计考虑。
     *
     * 响应: ActionResult
     *   payload 包含 patients 列表
     */
    @GetMapping("/patients")
    public ActionResult getPatients(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) String gender,
                                    @RequestParam(required = false) String loginStatus,
                                    HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Patient> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("contact", keyword)
                    .or().like("id_card", keyword));
        }
        if (!isBlank(gender)) wrapper.eq("gender", gender);
        List<Patient> patients = patientMapper.selectList(wrapper);
        attachPatientAccounts(patients);
        String status = asString(loginStatus);
        if (!isBlank(status)) {
            patients = patients.stream()
                    .filter(patient -> status.equals(patient.getLoginStatus()))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("patients", patients));
    }

    /**
     * 新增患者（禁用）
     * POST /api/admin/patients
     *
     * 设计说明:
     *   管理员不能新增患者账号。患者需通过前台的注册功能自行注册，
     *   确保患者信息的真实性和患者对自身数据的控制权。
     *
     * 响应: ActionResult.fail
     */
    @PostMapping("/patients")
    @Transactional
    public ActionResult createPatient(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.fail("管理员不能新增患者账号，患者需自行注册");
    }

    /**
     * 修改患者信息（禁用）
     * PUT /api/admin/patients/{id}
     *
     * 设计说明:
     *   管理员无权修改患者个人信息，患者需自行通过个人中心修改。
     *
     * 响应: ActionResult.fail
     */
    @PutMapping("/patients/{id}")
    public ActionResult updatePatient(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                      HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.fail("管理员无权修改患者个人信息");
    }

    /**
     * 重置患者密码（禁用）
     * PUT /api/admin/patients/{id}/password
     *
     * 设计说明:
     *   管理员无权重置患者密码，患者需通过个人中心的密码修改功能自行修改。
     *
     * 响应: ActionResult.fail
     */
    @PutMapping("/patients/{id}/password")
    public ActionResult resetPatientPassword(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                             HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.fail("管理员无权重置患者密码");
    }

    /**
     * 删除患者账号（禁用）
     * DELETE /api/admin/patients/{id}
     *
     * 设计说明:
     *   管理员无权删除患者账号，患者需自行通过个人中心注销。
     *
     * 响应: ActionResult.fail
     */
    @DeleteMapping("/patients/{id}")
    @Transactional
    public ActionResult deletePatient(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.fail("管理员无权删除患者账号");
    }

    // ==================== 药品管理 ====================

    /**
     * 查询药品列表
     * GET /api/admin/drugs
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配药品名称(name)、规格(specification)
     *   - lowStock (可选): 是否只显示库存不足的药品（库存 <= 80）
     *
     * 响应: ActionResult
     *   payload 包含 drugs 列表，每条包含药品的 id、name、price、stock、specification
     */
    @GetMapping("/drugs")
    public ActionResult getDrugs(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) Boolean lowStock,
                                 HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Drug> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("specification", keyword));
        }
        if (Boolean.TRUE.equals(lowStock)) wrapper.le("stock", 80);
        return ActionResult.ok("ok", Map.of("drugs", drugMapper.selectList(wrapper)));
    }

    /**
     * 新增药品
     * POST /api/admin/drugs
     *
     * 权限: 需要管理员登录
     *
     * 请求体 (JSON):
     *   - name: 药品名称（必填）
     *   - price: 单价（不能小于0）
     *   - stock: 库存数量（不能小于0）
     *   - specification: 规格
     *
     * 响应: ActionResult
     *   payload 包含 drug 对象
     */
    @PostMapping("/drugs")
    public ActionResult createDrug(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Drug drug = buildDrug(body);
        if (isBlank(drug.getName())) return ActionResult.fail("药品名称不能为空");
        ActionResult validation = validateDrug(drug);
        if (validation != null) return validation;
        drugMapper.insert(drug);
        return ActionResult.ok("药品已新增", Map.of("drug", drug));
    }

    /**
     * 修改药品信息
     * PUT /api/admin/drugs/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 药品ID
     *
     * 响应: ActionResult
     */
    @PutMapping("/drugs/{id}")
    public ActionResult updateDrug(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                   HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Drug drug = buildDrug(body);
        drug.setMedicationId(id);
        ActionResult validation = validateDrug(drug);
        if (validation != null) return validation;
        return mutationResult(drugMapper.updateById(drug), "药品已更新", "药品不存在或未变更");
    }

    /**
     * 删除药品
     * DELETE /api/admin/drugs/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 药品ID
     *
     * 业务约束:
     *   已有处方明细的药品不可删除，防止破坏历史处方数据的完整性。
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/drugs/{id}")
    public ActionResult deleteDrug(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (orderDetailMapper.selectCount(new QueryWrapper<OrderDetail>().eq("medication_id", id)) > 0) {
            return ActionResult.fail("该药品已有处方明细，不能删除");
        }
        return deleteResult(() -> drugMapper.deleteById(id), "药品已删除");
    }

    // ==================== 病房管理 ====================

    /**
     * 查询病房列表
     * GET /api/admin/wards
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配病房类型(type)、位置(location)
     *   - availableOnly (可选): 是否只显示有空床的病房（availableBeds > 0）
     *
     * 响应: ActionResult
     *   payload 包含 wards 列表，每条包含病房的 id、type、location、totalCapacity、availableBeds、cost
     */
    @GetMapping("/wards")
    public ActionResult getWards(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) Boolean availableOnly,
                                 HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Ward> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("type", keyword)
                    .or().like("location", keyword));
        }
        if (Boolean.TRUE.equals(availableOnly)) wrapper.gt("available_beds", 0);
        return ActionResult.ok("ok", Map.of("wards", wardMapper.selectList(wrapper)));
    }

    /**
     * 新增病房
     * POST /api/admin/wards
     *
     * 权限: 需要管理员登录
     *
     * 请求体 (JSON):
     *   - type: 病房类型（必填，如"普通病房"、"VIP病房"）
     *   - location: 病房位置
     *   - totalCapacity: 床位总数（不能小于0）
     *   - availableBeds: 可用床位数（不能小于0，不能大于totalCapacity）
     *   - cost: 床位费/天（不能小于0）
     *
     * 响应: ActionResult
     *   payload 包含 ward 对象
     */
    @PostMapping("/wards")
    public ActionResult createWard(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Ward ward = buildWard(body);
        if (isBlank(ward.getType())) return ActionResult.fail("病房类型不能为空");
        ActionResult validation = validateWard(ward);
        if (validation != null) return validation;
        wardMapper.insert(ward);
        return ActionResult.ok("病房已新增", Map.of("ward", ward));
    }

    /**
     * 修改病房信息
     * PUT /api/admin/wards/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 病房ID
     *
     * 响应: ActionResult
     */
    @PutMapping("/wards/{id}")
    public ActionResult updateWard(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                   HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Ward ward = buildWard(body);
        ward.setWardId(id);
        ActionResult validation = validateWard(ward);
        if (validation != null) return validation;
        return mutationResult(wardMapper.updateById(ward), "病房已更新", "病房不存在或未变更");
    }

    /**
     * 删除病房
     * DELETE /api/admin/wards/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 病房ID
     *
     * 业务约束:
     *   已有住院记录的病房不可删除，防止破坏住院历史数据的完整性。
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/wards/{id}")
    public ActionResult deleteWard(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (admissionRecordMapper.selectCount(new QueryWrapper<AdmissionRecord>().eq("ward_id", id)) > 0) {
            return ActionResult.fail("该病房已有住院记录，不能删除");
        }
        return deleteResult(() -> wardMapper.deleteById(id), "病房已删除");
    }

    // ==================== 药房管理 ====================

    /**
     * 查询药房列表
     * GET /api/admin/pharmacies
     *
     * 权限: 需要管理员登录
     *
     * 请求参数:
     *   - q (可选): 搜索关键词，模糊匹配药房名称(name)、位置(location)、联系方式(contact)
     *
     * 响应: ActionResult
     *   payload 包含 pharmacies 列表
     */
    @GetMapping("/pharmacies")
    public ActionResult getPharmacies(@RequestParam(required = false) String q, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Pharmacy> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("location", keyword)
                    .or().like("contact", keyword));
        }
        return ActionResult.ok("ok", Map.of("pharmacies", pharmacyMapper.selectList(wrapper)));
    }

    /**
     * 新增药房
     * POST /api/admin/pharmacies
     *
     * 权限: 需要管理员登录
     *
     * 请求体 (JSON):
     *   - name: 药房名称（必填）
     *   - location: 药房位置
     *   - contact: 药房联系方式
     *
     * 响应: ActionResult
     *   payload 包含 pharmacy 对象
     */
    @PostMapping("/pharmacies")
    public ActionResult createPharmacy(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Pharmacy pharmacy = buildPharmacy(body);
        if (isBlank(pharmacy.getName())) return ActionResult.fail("药房名称不能为空");
        pharmacyMapper.insert(pharmacy);
        return ActionResult.ok("药房已新增", Map.of("pharmacy", pharmacy));
    }

    /**
     * 修改药房信息
     * PUT /api/admin/pharmacies/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 药房ID
     *
     * 响应: ActionResult
     */
    @PutMapping("/pharmacies/{id}")
    public ActionResult updatePharmacy(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                       HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Pharmacy pharmacy = buildPharmacy(body);
        pharmacy.setPharmacyId(id);
        return mutationResult(pharmacyMapper.updateById(pharmacy), "药房已更新", "药房不存在或未变更");
    }

    /**
     * 删除药房
     * DELETE /api/admin/pharmacies/{id}
     *
     * 权限: 需要管理员登录
     *
     * 路径参数:
     *   - id: 药房ID
     *
     * 业务约束:
     *   已有药品订单的药房不可删除，防止破坏订单数据的完整性。
     *
     * 响应: ActionResult
     */
    @DeleteMapping("/pharmacies/{id}")
    public ActionResult deletePharmacy(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("pharmacy_id", id)) > 0) {
            return ActionResult.fail("该药房已有药品订单，不能删除");
        }
        return deleteResult(() -> pharmacyMapper.deleteById(id), "药房已删除");
    }

    // ==================== 权限校验 ====================

    /**
     * 校验管理员权限
     *
     * 通过检查HttpSession中的adminUserId属性判断当前用户是否为管理员。
     * 所有管理员接口在执行前都应调用此方法进行权限校验。
     *
     * @return 无权限时返回ActionFail，有权时返回null
     */
    private ActionResult requireAdmin(HttpSession session) {
        return session.getAttribute("adminUserId") != null ? null : ActionResult.fail("无管理员权限");
    }

    // ==================== 对象构建方法 ====================

    /**
     * 从请求体中构建Department对象
     */
    private Department buildDepartment(Map<String, Object> body) {
        Department department = new Department();
        department.setName(asString(body.get("name")));
        department.setLocation(asString(body.get("location")));
        department.setContact(asString(body.get("contact")));
        return department;
    }

    /**
     * 从请求体中构建Doctor对象
     */
    private Doctor buildDoctor(Map<String, Object> body) {
        Doctor doctor = new Doctor();
        doctor.setDepartmentId(asLong(body.get("departmentId")));
        doctor.setName(asString(body.get("name")));
        doctor.setAge(asInteger(body.get("age")));
        doctor.setGender(asString(body.get("gender")));
        doctor.setContact(asString(body.get("contact")));
        doctor.setIdCard(asString(body.get("idCard")));
        return doctor;
    }

    /**
     * 从请求体中构建Nurse对象
     */
    private Nurse buildNurse(Map<String, Object> body) {
        Nurse nurse = new Nurse();
        nurse.setDepartmentId(asLong(body.get("departmentId")));
        nurse.setName(asString(body.get("name")));
        nurse.setAge(asInteger(body.get("age")));
        nurse.setGender(asString(body.get("gender")));
        nurse.setContact(asString(body.get("contact")));
        nurse.setIdCard(asString(body.get("idCard")));
        return nurse;
    }

    /**
     * 从请求体中构建Patient对象
     */
    private Patient buildPatient(Map<String, Object> body) {
        Patient patient = new Patient();
        patient.setName(asString(body.get("name")));
        patient.setAge(asInteger(body.get("age")));
        patient.setGender(asString(body.get("gender")));
        patient.setContact(asString(body.get("contact")));
        patient.setIdCard(asString(body.get("idCard")));
        return patient;
    }

    /**
     * 从请求体中构建Drug对象
     */
    private Drug buildDrug(Map<String, Object> body) {
        Drug drug = new Drug();
        drug.setName(asString(body.get("name")));
        drug.setPrice(asBigDecimal(body.get("price")));
        drug.setStock(asInteger(body.get("stock")));
        drug.setSpecification(asString(body.get("specification")));
        return drug;
    }

    /**
     * 从请求体中构建Ward对象
     */
    private Ward buildWard(Map<String, Object> body) {
        Ward ward = new Ward();
        ward.setType(asString(body.get("type")));
        ward.setLocation(asString(body.get("location")));
        ward.setTotalCapacity(asInteger(body.get("totalCapacity")));
        ward.setAvailableBeds(asInteger(body.get("availableBeds")));
        ward.setCost(asBigDecimal(body.get("cost")));
        return ward;
    }

    /**
     * 从请求体中构建Pharmacy对象
     */
    private Pharmacy buildPharmacy(Map<String, Object> body) {
        Pharmacy pharmacy = new Pharmacy();
        pharmacy.setName(asString(body.get("name")));
        pharmacy.setLocation(asString(body.get("location")));
        pharmacy.setContact(asString(body.get("contact")));
        return pharmacy;
    }

    // ==================== 数据附加方法（填充显示所需关联信息） ====================

    /**
     * 为医生列表附加科室名称
     */
    private void attachDepartmentNames(List<Doctor> doctors) {
        Map<Long, String> departmentNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getName, (left, right) -> left));
        doctors.forEach(doctor -> doctor.setDepartmentName(departmentNames.get(doctor.getDepartmentId())));
    }

    /**
     * 为预约列表附加患者姓名、医生姓名、科室名称
     */
    private void attachAppointmentInfo(List<Appointment> appointments) {
        Map<Long, String> departmentNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getName, (left, right) -> left));
        Map<Long, String> departmentLocations = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getLocation, (left, right) -> left));
        appointments.forEach(appointment -> {
            Patient patient = patientMapper.selectById(appointment.getPatientId());
            Doctor doctor = doctorMapper.selectById(appointment.getDoctorId());
            appointment.setPatientName(patient == null ? null : patient.getName());
            appointment.setDoctorName(doctor == null ? null : doctor.getName());
            appointment.setDepartmentName(departmentNames.get(appointment.getDepartmentId()));
            appointment.setDepartmentLocation(departmentLocations.get(appointment.getDepartmentId()));
        });
    }

    /**
     * 为医生列表附加登录账号信息（accountId、username、loginStatus）
     */
    private void attachDoctorAccounts(List<Doctor> doctors) {
        doctors.forEach(doctor -> {
            DoctorAccount account = doctorAccountMapper.getByDoctorId(doctor.getDoctorId());
            if (account != null) {
                doctor.setAccountId(account.getAccountId());
                doctor.setUsername(account.getUsername());
                doctor.setLoginStatus(account.getLoginStatus());
            }
        });
    }

    /**
     * 为医生列表附加关联的护士信息（nurseIds、nurseNames）
     */
    private void attachDoctorNurses(List<Doctor> doctors) {
        doctors.forEach(doctor -> {
            doctor.setNurseIds(doctorNurseRelationMapper.getNurseIdsByDoctorId(doctor.getDoctorId()));
            doctor.setNurseNames(doctorNurseRelationMapper.getNurseNamesByDoctorId(doctor.getDoctorId()));
        });
    }

    /**
     * 为护士列表附加科室名称、登录账号信息、关联医生信息
     */
    private void attachNurseInfo(List<Nurse> nurses) {
        Map<Long, String> departmentNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getName, (left, right) -> left));
        nurses.forEach(nurse -> {
            nurse.setDepartmentName(departmentNames.get(nurse.getDepartmentId()));
            NurseAccount account = nurseAccountMapper.getByNurseId(nurse.getNurseId());
            if (account != null) {
                nurse.setAccountId(account.getAccountId());
                nurse.setUsername(account.getUsername());
                nurse.setLoginStatus(account.getLoginStatus());
            }
            nurse.setDoctorIds(doctorNurseRelationMapper.getDoctorIdsByNurseId(nurse.getNurseId()));
            nurse.setDoctorNames(doctorNurseRelationMapper.getDoctorNamesByNurseId(nurse.getNurseId()));
        });
    }

    /**
     * 为患者列表附加登录账号信息（accountId、username、loginStatus）
     */
    private void attachPatientAccounts(List<Patient> patients) {
        patients.forEach(patient -> {
            PatientAccount account = patientAccountMapper.getByPatientId(patient.getPatientId());
            if (account != null) {
                patient.setAccountId(account.getAccountId());
                patient.setUsername(account.getUsername());
                patient.setLoginStatus(account.getLoginStatus());
            }
        });
    }

    // ==================== 数据校验方法 ====================

    /**
     * 校验医生信息有效性
     * 校验项: 身份证号不为空且不重复、科室存在、年龄在1-120之间
     */
    private ActionResult validateDoctor(Doctor doctor, Long currentDoctorId) {
        if (isBlank(doctor.getIdCard())) {
            return ActionResult.fail("医生身份证号不能为空");
        }
        if (doctor.getDepartmentId() == null || departmentMapper.selectById(doctor.getDepartmentId()) == null) {
            return ActionResult.fail("请选择有效科室");
        }
        if (doctor.getAge() != null && (doctor.getAge() <= 0 || doctor.getAge() > 120)) {
            return ActionResult.fail("医生年龄必须在1到120之间");
        }
        if (!isBlank(doctor.getIdCard())) {
            QueryWrapper<Doctor> wrapper = new QueryWrapper<Doctor>().eq("id_card", doctor.getIdCard());
            if (currentDoctorId != null) wrapper.ne("doctor_id", currentDoctorId);
            if (doctorMapper.selectCount(wrapper) > 0) return ActionResult.fail("医生身份证号已存在");
        }
        return null;
    }

    /**
     * 校验护士信息有效性
     * 校验项: 姓名不为空、身份证号不为空且不重复、科室存在、年龄在1-120之间
     */
    private ActionResult validateNurse(Nurse nurse, Long currentNurseId) {
        if (isBlank(nurse.getName())) {
            return ActionResult.fail("护士姓名不能为空");
        }
        if (isBlank(nurse.getIdCard())) {
            return ActionResult.fail("护士身份证号不能为空");
        }
        if (nurse.getDepartmentId() == null || departmentMapper.selectById(nurse.getDepartmentId()) == null) {
            return ActionResult.fail("请选择有效科室");
        }
        if (nurse.getAge() != null && (nurse.getAge() <= 0 || nurse.getAge() > 120)) {
            return ActionResult.fail("护士年龄必须在1到120之间");
        }
        if (!isBlank(nurse.getIdCard())) {
            QueryWrapper<Nurse> wrapper = new QueryWrapper<Nurse>().eq("id_card", nurse.getIdCard());
            if (currentNurseId != null) wrapper.ne("nurse_id", currentNurseId);
            if (nurseMapper.selectCount(wrapper) > 0) return ActionResult.fail("护士身份证号已存在");
        }
        return null;
    }

    /**
     * 校验医生-护士分配的合法性
     * 规则: 每名医生必须且只能分配一名同科室的负责护士
     */
    private ActionResult validateDoctorNurseAssignment(Doctor doctor, List<Long> nurseIds) {
        if (nurseIds.size() != 1) {
            return ActionResult.fail("每名医生必须且只能分配一名同科室负责护士");
        }
        for (Long nurseId : nurseIds) {
            Nurse nurse = nurseMapper.selectById(nurseId);
            if (nurse == null) return ActionResult.fail("所选护士不存在: " + nurseId);
            if (!nurse.getDepartmentId().equals(doctor.getDepartmentId())) {
                return ActionResult.fail("护士必须与医生属于同一科室: " + nurse.getName());
            }
        }
        return null;
    }

    /**
     * 校验护士-医生分配的合法性
     * 规则: 分配的医生必须与护士属于同一科室
     */
    private ActionResult validateNurseDoctorAssignment(Nurse nurse, List<Long> doctorIds) {
        for (Long doctorId : doctorIds) {
            Doctor doctor = doctorMapper.selectById(doctorId);
            if (doctor == null) return ActionResult.fail("所选医生不存在: " + doctorId);
            if (doctor.getDepartmentId() == null || !doctor.getDepartmentId().equals(nurse.getDepartmentId())) {
                return ActionResult.fail("医生必须与护士属于同一科室: " + doctor.getName());
            }
        }
        return null;
    }

    /**
     * 从请求体中提取护士ID列表
     * 支持两种格式: nurseIds（数组）或 nurseId（单个值）
     */
    private List<Long> doctorNurseIds(Map<String, Object> body) {
        List<Long> nurseIds = asLongList(body.get("nurseIds"));
        if (!nurseIds.isEmpty()) return nurseIds;
        Long nurseId = asLong(body.get("nurseId"));
        return nurseId == null ? List.of() : List.of(nurseId);
    }

    /**
     * 从请求体中提取医生ID列表
     */
    private List<Long> nurseDoctorIds(Map<String, Object> body) {
        return asLongList(body.get("doctorIds"));
    }

    /**
     * 校验患者信息有效性
     * 校验项: 身份证号不为空且不重复、年龄在1-150之间
     */
    private ActionResult validatePatient(Patient patient, Long currentPatientId) {
        if (isBlank(patient.getIdCard())) {
            return ActionResult.fail("患者身份证号不能为空");
        }
        if (patient.getAge() != null && (patient.getAge() <= 0 || patient.getAge() > 150)) {
            return ActionResult.fail("患者年龄必须在1到150之间");
        }
        if (!isBlank(patient.getIdCard())) {
            QueryWrapper<Patient> wrapper = new QueryWrapper<Patient>().eq("id_card", patient.getIdCard());
            if (currentPatientId != null) wrapper.ne("patient_id", currentPatientId);
            if (patientMapper.selectCount(wrapper) > 0) return ActionResult.fail("患者身份证号已存在");
        }
        return null;
    }

    /**
     * 校验药品信息有效性
     * 校验项: 单价 >= 0、库存 >= 0
     */
    private ActionResult validateDrug(Drug drug) {
        if (drug.getPrice() != null && drug.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            return ActionResult.fail("药品单价不能小于0");
        }
        if (drug.getStock() != null && drug.getStock() < 0) {
            return ActionResult.fail("药品库存不能小于0");
        }
        return null;
    }

    /**
     * 校验病房信息有效性
     * 校验项: 床位总数 >= 0、可用床位数 >= 0、可用床位数 <= 床位总数、床位费 >= 0
     */
    private ActionResult validateWard(Ward ward) {
        if (ward.getTotalCapacity() != null && ward.getTotalCapacity() < 0) {
            return ActionResult.fail("床位总数不能小于0");
        }
        if (ward.getAvailableBeds() != null && ward.getAvailableBeds() < 0) {
            return ActionResult.fail("可用床位不能小于0");
        }
        if (ward.getTotalCapacity() != null && ward.getAvailableBeds() != null
                && ward.getAvailableBeds() > ward.getTotalCapacity()) {
            return ActionResult.fail("可用床位不能大于床位总数");
        }
        if (ward.getCost() != null && ward.getCost().compareTo(BigDecimal.ZERO) < 0) {
            return ActionResult.fail("床位费不能小于0");
        }
        return null;
    }

    // ==================== 业务数据关联检查方法 ====================

    /**
     * 检查医生是否有业务数据关联（预约、病历、药品订单）
     * @return true表示有关联数据，false表示可以安全删除
     */
    private boolean doctorHasBusinessData(Long doctorId) {
        return appointmentMapper.selectCount(new QueryWrapper<Appointment>().eq("doctor_id", doctorId)) > 0
                || medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>().eq("doctor_id", doctorId)) > 0
                || medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("doctor_id", doctorId)) > 0;
    }

    /**
     * 检查患者是否有业务数据关联（预约、病历、药品订单、住院记录）
     * @return true表示有关联数据，false表示可以安全删除
     */
    private boolean patientHasBusinessData(Long patientId) {
        return appointmentMapper.selectCount(new QueryWrapper<Appointment>().eq("patient_id", patientId)) > 0
                || medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>().eq("patient_id", patientId)) > 0
                || medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("patient_id", patientId)) > 0
                || admissionRecordMapper.selectCount(new QueryWrapper<AdmissionRecord>().eq("patient_id", patientId)) > 0;
    }

    /**
     * 检查护士是否有业务数据关联（医护关系、取药确认、签到记录、住院护理关系、护理记录）
     * @return true表示有关联数据，false表示可以安全删除
     */
    private boolean nurseHasBusinessData(Long nurseId) {
        return doctorNurseRelationMapper.selectCount(new QueryWrapper<DoctorNurseRelation>().eq("nurse_id", nurseId)) > 0
                || medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("pickup_nurse_id", nurseId)) > 0
                || checkInRecordMapper.selectCount(new QueryWrapper<CheckInRecord>().eq("nurse_id", nurseId)) > 0
                || admissionNurseRelationMapper.selectCount(new QueryWrapper<AdmissionNurseRelation>().eq("nurse_id", nurseId)) > 0
                || nursingRecordMapper.selectCount(new QueryWrapper<NursingRecord>().eq("nurse_id", nurseId)) > 0;
    }

    // ==================== 通用操作结果辅助方法 ====================

    /**
     * 根据更新行数返回成功或失败结果
     */
    private ActionResult mutationResult(int changed, String successMessage, String failMessage) {
        return changed > 0 ? ActionResult.ok(successMessage) : ActionResult.fail(failMessage);
    }

    /**
     * 执行删除操作并处理可能的异常
     * 捕获DataIntegrityViolationException（外键约束异常）并返回友好提示
     */
    private ActionResult deleteResult(Supplier<Integer> deleteAction, String successMessage) {
        try {
            int changed = deleteAction.get();
            return changed > 0 ? ActionResult.ok(successMessage) : ActionResult.fail("数据不存在");
        } catch (DataIntegrityViolationException e) {
            return ActionResult.fail("存在关联业务数据，不能删除");
        }
    }

    // ==================== 账号格式相关方法 ====================

    /**
     * 获取医生登录账号名
     * 优先使用请求体中的username，若未传入则自动生成 dc+6位ID 格式
     */
    private String doctorUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? formatDoctorUsername(id) : username;
    }

    /**
     * 获取患者登录账号名
     * 优先使用请求体中的username，若未传入则自动生成 p+6位ID 格式
     */
    private String patientUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? formatPatientUsername(id) : username;
    }

    /**
     * 获取护士登录账号名
     * 优先使用请求体中的username，若未传入则自动生成 nur+6位ID 格式
     */
    private String nurseUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? formatNurseUsername(id) : username;
    }

    /**
     * 格式化医生账号名: dc + 6位零填充数字（如 dc000001）
     */
    private String formatDoctorUsername(Long doctorId) {
        return "dc" + String.format("%06d", doctorId);
    }

    /**
     * 格式化患者账号名: p + 6位零填充数字（如 p000001）
     */
    private String formatPatientUsername(Long patientId) {
        return "p" + String.format("%06d", patientId);
    }

    /**
     * 格式化护士账号名: nur + 6位零填充数字（如 nur000001）
     */
    private String formatNurseUsername(Long nurseId) {
        return "nur" + String.format("%06d", nurseId);
    }

    /**
     * 校验医生账号名格式: dc + 6位数字（如 dc000001）
     */
    private boolean isDoctorUsername(String username) {
        return username != null && username.matches("^dc\\d{6}$");
    }

    /**
     * 校验患者账号名格式: p + 6位数字（如 p000001）
     */
    private boolean isPatientUsername(String username) {
        return username != null && username.matches("^p\\d{6}$");
    }

    /**
     * 校验护士账号名格式: nur + 6位数字（如 nur000001）
     */
    private boolean isNurseUsername(String username) {
        return username != null && username.matches("^nur\\d{6}$");
    }

    // ==================== 医护关系同步方法 ====================

    /**
     * 同步医生的护士分配关系
     * 先删除旧关系，再插入新关系（全量替换策略）
     */
    private void syncDoctorNurses(Long doctorId, List<Long> nurseIds) {
        doctorNurseRelationMapper.deleteByDoctorId(doctorId);
        for (Long nurseId : nurseIds) {
            DoctorNurseRelation relation = new DoctorNurseRelation();
            relation.setDoctorId(doctorId);
            relation.setNurseId(nurseId);
            doctorNurseRelationMapper.insert(relation);
        }
    }

    /**
     * 同步护士的医生分配关系
     * 先删除旧关系、清理旧医生关系，再插入新关系（全量替换策略）
     */
    private void syncNurseDoctors(Long nurseId, List<Long> doctorIds) {
        doctorNurseRelationMapper.deleteByNurseId(nurseId);
        for (Long doctorId : doctorIds) {
            doctorNurseRelationMapper.deleteByDoctorId(doctorId);
            DoctorNurseRelation relation = new DoctorNurseRelation();
            relation.setDoctorId(doctorId);
            relation.setNurseId(nurseId);
            doctorNurseRelationMapper.insert(relation);
        }
    }

    /**
     * 获取账号密码
     * 优先使用请求体中的password，若未传入则使用默认密码"123456"
     */
    private String accountPassword(Map<String, Object> body) {
        String password = asString(body.get("password"));
        return isBlank(password) ? "123456" : password;
    }

    // ==================== 类型安全转换工具方法 ====================

    /**
     * 安全转换为非空字符串，空值返回null
     */
    private String asString(Object value) {
        if (value == null) return null;
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }

    /**
     * 安全转换为Long，支持Number和字符串类型
     */
    private Long asLong(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        if (value instanceof Number number) return number.longValue();
        return Long.valueOf(value.toString().trim());
    }

    /**
     * 安全转换为Long列表
     * 支持List格式（JSON数组）和逗号分隔字符串两种输入格式
     * 自动去重和过滤null值
     */
    private List<Long> asLongList(Object value) {
        if (value == null) return List.of();
        if (value instanceof List<?> list) {
            return list.stream()
                    .map(this::asLong)
                    .filter(item -> item != null)
                    .distinct()
                    .toList();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) return List.of();
        return java.util.Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(Long::valueOf)
                .distinct()
                .toList();
    }

    /**
     * 安全转换为Integer，支持Number和字符串类型
     */
    private Integer asInteger(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        if (value instanceof Number number) return number.intValue();
        return Integer.valueOf(value.toString().trim());
    }

    /**
     * 安全转换为BigDecimal，支持BigDecimal、Number和字符串类型
     */
    private BigDecimal asBigDecimal(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        return new BigDecimal(value.toString().trim());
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
     * 判断字符串是否为null或空白
     */
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * 判断字符串是否包含关键词（大小写敏感）
     * value为null时返回false
     */
    private boolean containsKeyword(String value, String keyword) {
        return value != null && keyword != null && value.contains(keyword);
    }
}
