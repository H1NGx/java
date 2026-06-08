package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.application.dto.LoginDTO;
import com.emr.domain.entity.AdminAccount;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.domain.entity.Nurse;
import com.emr.domain.entity.NurseAccount;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.infrastructure.mapper.AdminAccountMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.NurseAccountMapper;
import com.emr.infrastructure.mapper.NurseMapper;
import com.emr.infrastructure.mapper.PatientAccountMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 登录控制类 —— 应用层服务，协调整个登录业务流程。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），接收来自表示层的登录请求
 * - 调度 domain 层的账户实体完成密码验证，调度 infrastructure 层的 Mapper 完成持久化
 * - 作为登录顺序图的控制者，串联"输入校验→账号查找→密码验证→状态更新→返回基础信息"全流程
 *
 * 支持的登录角色：管理员(admin)、医生(doctor)、护士(nurse)、患者(patient)、医护人员(staff)
 *
 * 涉及文档：图6 登录顺序图、图34 边界类图
 *
 * 主要方法: verifyLoginInfo（登录验证主入口）、getBaseInfo（获取用户基础信息）、
 *           updateLoginStatus（更新登录状态）
 */
@Service
@RequiredArgsConstructor
public class LoginController {

    /** 医生账户数据访问 */
    private final DoctorAccountMapper doctorAccountMapper;
    /** 患者账户数据访问 */
    private final PatientAccountMapper patientAccountMapper;
    /** 护士账户数据访问 */
    private final NurseAccountMapper nurseAccountMapper;
    /** 管理员账户数据访问 */
    private final AdminAccountMapper adminAccountMapper;
    /** 医生基础信息数据访问 */
    private final DoctorMapper doctorMapper;
    /** 患者基础信息数据访问 */
    private final PatientMapper patientMapper;
    /** 护士基础信息数据访问 */
    private final NurseMapper nurseMapper;

    /**
     * 登录验证主入口 —— 验证用户凭据并完成登录。
     *
     * 业务流程（对应图6 登录顺序图）：
     * 1. 参数规范化校验（去空格、判空）
     * 2. 根据前端传入的角色(role)分发到对应的验证方法
     * 3. 验证成功返回用户基础信息及角色标识，失败返回错误原因
     *
     * @param dto 登录请求数据，包含 username（用户名）、password（密码）、role（角色）
     * @return ActionResult
     *         - 成功：data 中包含 "user"(用户实体对象) 和 "role"(角色字符串)
     *         - 失败：message 中给出具体原因（用户不存在、密码错误、角色不正确等）
     *
     * 关键决策点：通过 switch 表达式按角色分流，各角色的验证逻辑相互独立，
     *           便于后续单独扩展某种角色的登录逻辑（如增加验证码、MFA等）
     */
    public ActionResult verifyLoginInfo(LoginDTO dto) {
        // 第一步：统一做参数规范化校验，避免空值或纯空格输入进入后续流程
        ActionResult baseCheck = normalizeLoginDTO(dto);
        if (!baseCheck.isSuccess()) return baseCheck;

        // 第二步：按角色分发到对应的私有验证方法
        return switch (dto.getRole()) {
            case "admin" -> verifyAdmin(dto);
            case "doctor" -> verifyDoctor(dto);
            case "nurse" -> verifyNurse(dto);
            case "patient" -> verifyPatient(dto);
            case "staff" -> verifyStaff(dto);
            default -> ActionResult.fail("用户角色不正确");
        };
    }

    /**
     * 医护人员登录验证 —— 按管理员、医生、护士的顺序依次尝试匹配。
     *
     * 业务场景：医护人员在登录时可选择 "staff" 角色，系统自动判断其实际身份，
     *          避免了医护人员需要区分自己是管理员/医生/护士的认知负担。
     *
     * 决策逻辑（优先级顺序）：
     * 1. 先在 admin 表中查找 → 找到则按管理员验证
     * 2. 再在 doctor 表中查找 → 找到则按医生验证
     * 3. 最后在 nurse 表中查找 → 找到则按护士验证
     * 4. 三者都不存在 → 返回"医护账号不存在"
     *
     * @param dto 登录请求数据
     * @return ActionResult 登录成功/失败结果
     */
    public ActionResult verifyStaff(LoginDTO dto) {
        // 统一参数校验
        ActionResult baseCheck = normalizeLoginDTO(dto);
        if (!baseCheck.isSuccess()) return baseCheck;

        // 优先级1：尝试作为管理员登录
        AdminAccount adminAccount = adminAccountMapper.getByUsername(dto.getUsername());
        if (adminAccount != null) {
            return verifyAdmin(dto);
        }

        // 优先级2：尝试作为医生登录
        DoctorAccount doctorAccount = doctorAccountMapper.getByUsername(dto.getUsername());
        if (doctorAccount != null) {
            return verifyDoctor(dto);
        }

        // 优先级3：尝试作为护士登录
        NurseAccount nurseAccount = nurseAccountMapper.getByUsername(dto.getUsername());
        if (nurseAccount != null) {
            return verifyNurse(dto);
        }

        // 全部未命中
        return ActionResult.fail("医护账号不存在，请确认账号是否为管理员、医生或护士账号");
    }

    /**
     * 获取用户基础信息 —— 登录成功后，前端调用此方法获取用户实体用于展示和后续操作。
     *
     * 根据角色从对应的表中查询并返回用户基础信息实体对象。
     *
     * @param userId 用户ID（不同角色对应不同的ID字段：doctorId/patientId/nurseId/accountId）
     * @param role   角色标识：doctor / patient / nurse / admin
     * @return Object 用户实体对象（实际类型：Doctor / Patient / Nurse / AdminAccount）
     *         —— 使用 Object 返回值是为了支持多态返回，调用方根据 role 自行判断类型
     *
     * 注意：管理员角色没有独立的基础信息表，直接返回 AdminAccount 对象
     */
    public Object getBaseInfo(Long userId, String role) {
        if ("doctor".equals(role)) {
            return doctorMapper.getByDoctorId(userId);
        } else if ("patient".equals(role)) {
            return patientMapper.getByPatientId(userId);
        } else if ("nurse".equals(role)) {
            return nurseMapper.getByNurseId(userId);
        } else {
            // admin 及其他角色：从管理员账户表查询
            return adminAccountMapper.selectById(userId);
        }
    }

    /**
     * 更新用户登录状态 —— 登录成功后标记为"已登录"，退出登录时标记为"未登录"。
     *
     * 根据角色更新对应账户表中的 login_status 字段，用于追踪在线状态。
     *
     * @param userId 用户ID（与 getBaseInfo 中的语义相同）
     * @param role   角色标识
     * @param status 目标状态值，如 "已登录"/"未登录"
     */
    public void updateLoginStatus(Long userId, String role, String status) {
        if ("doctor".equals(role)) {
            doctorAccountMapper.updateLoginStatus(userId, status);
        } else if ("patient".equals(role)) {
            patientAccountMapper.updateLoginStatus(userId, status);
        } else if ("nurse".equals(role)) {
            nurseAccountMapper.updateLoginStatus(userId, status);
        } else if ("admin".equals(role)) {
            adminAccountMapper.updateLoginStatus(userId, status);
        }
    }

    /**
     * 管理员登录验证（私有方法）。
     *
     * 业务流程：
     * 1. 根据用户名从 admin_account 表查找账户
     * 2. 调用实体对象的 verifyPassword 方法验证密码（领域逻辑）
     * 3. 登录成功后更新登录状态为"已登录"
     * 4. 返回账户信息（注意：管理员没有独立的 profile 表，直接返回账户对象）
     *
     * @param dto 登录请求数据
     * @return ActionResult 成功时 data 包含 AdminAccount 对象和 role="admin"
     */
    private ActionResult verifyAdmin(LoginDTO dto) {
        AdminAccount account = adminAccountMapper.getByUsername(dto.getUsername());
        if (account == null) return ActionResult.fail("用户不存在");
        if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
        account.updateLoginStatus("已登录");
        adminAccountMapper.updateLoginStatus(account.getAccountId(), "已登录");
        return ActionResult.ok("登录成功", Map.of("user", account, "role", "admin"));
    }

    /**
     * 医生登录验证（私有方法）。
     *
     * 业务流程：
     * 1. 从 doctor_account 表查找账户
     * 2. 密码验证
     * 3. 根据账户中的 doctorId 去 doctor 表查找医生基础信息
     * 4. 更新登录状态
     * 5. 返回 Doctor 基础信息对象（而非账户对象），供前端展示医生姓名、科室等
     *
     * 关键决策点：返回的是 Doctor 实体而非 DoctorAccount，
     *           因为前端需要的是可展示的基础信息（姓名、科室等），而非账户内部字段
     *
     * @param dto 登录请求数据
     * @return ActionResult 成功时 data 包含 Doctor 对象和 role="doctor"
     */
    private ActionResult verifyDoctor(LoginDTO dto) {
        DoctorAccount account = doctorAccountMapper.getByUsername(dto.getUsername());
        if (account == null) return ActionResult.fail("用户不存在");
        if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
        // 医生的展示信息来自 doctor 表，account 表仅存登录凭证
        Doctor doctor = doctorMapper.getByDoctorId(account.getDoctorId());
        if (doctor == null) return ActionResult.fail("医生基础信息不存在");
        account.updateLoginStatus("已登录");
        doctorAccountMapper.updateLoginStatus(account.getDoctorId(), "已登录");
        return ActionResult.ok("登录成功", Map.of("user", doctor, "role", "doctor"));
    }

    /**
     * 护士登录验证（私有方法）。
     *
     * 业务流程：与医生验证同理，从 nurse_account 查凭证 → 密码验证 → 查 nurse 基础信息 → 更新状态。
     *
     * @param dto 登录请求数据
     * @return ActionResult 成功时 data 包含 Nurse 对象和 role="nurse"
     */
    private ActionResult verifyNurse(LoginDTO dto) {
        NurseAccount account = nurseAccountMapper.getByUsername(dto.getUsername());
        if (account == null) return ActionResult.fail("用户不存在");
        if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
        Nurse nurse = nurseMapper.getByNurseId(account.getNurseId());
        if (nurse == null) return ActionResult.fail("护士基础信息不存在");
        account.updateLoginStatus("已登录");
        nurseAccountMapper.updateLoginStatus(account.getNurseId(), "已登录");
        return ActionResult.ok("登录成功", Map.of("user", nurse, "role", "nurse"));
    }

    /**
     * 患者登录验证（私有方法）。
     *
     * 业务流程：与医生/护士验证同理，从 patient_account 查凭证 → 密码验证 → 查 patient 基础信息 → 更新状态。
     *
     * @param dto 登录请求数据
     * @return ActionResult 成功时 data 包含 Patient 对象和 role="patient"
     */
    private ActionResult verifyPatient(LoginDTO dto) {
        PatientAccount account = patientAccountMapper.getByUsername(dto.getUsername());
        if (account == null) return ActionResult.fail("用户不存在");
        if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
        Patient patient = patientMapper.getByPatientId(account.getPatientId());
        if (patient == null) return ActionResult.fail("患者基础信息不存在");
        account.updateLoginStatus("已登录");
        patientAccountMapper.updateLoginStatus(account.getPatientId(), "已登录");
        return ActionResult.ok("登录成功", Map.of("user", patient, "role", "patient"));
    }

    /**
     * 登录参数规范化 —— 对前端传入的 LoginDTO 做统一的输入清洗和校验。
     *
     * 处理逻辑：
     * 1. null 检查：dto 本身为 null 或 username/password 为 null → 直接拒绝
     * 2. 去空格：对 username 做 trim，防止用户误输入前后空格
     * 3. 空字符串检查：trim 后为空也视为无效输入
     *
     * @param dto 登录请求数据
     * @return ActionResult
     *         - 成功：message 为 "ok"，dto 中的 username 已被 trim 处理
     *         - 失败：message 为 "用户名或密码不能为空"
     *
     * 设计考量：将参数清洗集中在一处，避免每个验证方法中重复编写 trim/判空逻辑。
     *          同时修改了 dto 的 username（trim 后），后续所有方法拿到的都是干净的值。
     */
    private ActionResult normalizeLoginDTO(LoginDTO dto) {
        if (dto == null || dto.getUsername() == null || dto.getPassword() == null) {
            return ActionResult.fail("用户名或密码不能为空");
        }
        dto.setUsername(dto.getUsername().trim());
        if (dto.getUsername().isEmpty() || dto.getPassword().isEmpty()) {
            return ActionResult.fail("用户名或密码不能为空");
        }
        return ActionResult.ok("ok");
    }
}
