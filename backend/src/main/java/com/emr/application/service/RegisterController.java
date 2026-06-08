package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.application.dto.RegisterDTO;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.PatientAccountMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.util.Map;

/**
 * 注册控制类 —— 应用层服务，协调患者和医生的注册业务流程。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），接收来自表示层的注册请求
 * - 协调 domain 层实体（Patient、Doctor、PatientAccount、DoctorAccount）的创建
 * - 调度 infrastructure 层的 Mapper 完成数据持久化
 * - 负责注册过程中的各项业务规则校验（身份证唯一性、密码强度、科室有效性等）
 *
 * 支持的注册角色：患者(patient)、医生(doctor)
 * 账户ID命名规则：患者 "p" + 6位ID（如 p000001），医生 "dc" + 6位ID（如 dc000001）
 *
 * 涉及文档：任务书注册顺序图、边界/控制类图
 *
 * 主要方法: verifyPasswordStrength（密码强度校验）、checkIDRepeat（身份证重复检查）、
 *           createPatientAccount（创建患者账户）、createDoctorAccount（创建医生账户）、
 *           verifyDoctor（验证医生注册附加信息）
 */
@Service
@RequiredArgsConstructor
public class RegisterController {

    /** 患者基础信息数据访问 */
    private final PatientMapper patientMapper;
    /** 医生基础信息数据访问 */
    private final DoctorMapper doctorMapper;
    /** 患者账户数据访问 */
    private final PatientAccountMapper patientAccountMapper;
    /** 医生账户数据访问 */
    private final DoctorAccountMapper doctorAccountMapper;
    /** 科室数据访问 */
    private final DepartmentMapper departmentMapper;

    /**
     * 验证密码强度 —— 对用户输入的密码做基本的强度要求校验。
     *
     * 当前规则：密码长度不小于6位。
     * 此为注册和修改密码流程的前置校验步骤，确保用户设置的密码达到最低安全标准。
     *
     * @param password 用户输入的原始密码
     * @return ActionResult
     *         - 成功：密码强度合格
     *         - 失败：给出具体的强度不足原因（如"密码至少需要6位"）
     */
    public ActionResult verifyPasswordStrength(String password) {
        if (password == null || password.length() < 6) {
            return ActionResult.fail("密码至少需要6位");
        }
        return ActionResult.ok("密码强度合格");
    }

    /**
     * 检查身份证号是否已被注册 —— 防止同一个身份证号重复注册。
     *
     * 业务规则：
     * - "doctor" 角色：仅在医生表中查重
     * - "patient" 角色：仅在患者表中查重
     * - 其他场景（如注册前全局校验）：同时在医生表和患者表中查重
     *
     * @param idCard 待检查的身份证号
     * @param role   注册角色标识（doctor / patient）
     * @return ActionResult
     *         - 成功("ID可用")：该身份证号未被占用
     *         - 失败("该身份证号已注册")：数据库中已存在相同身份证号
     */
    public ActionResult checkIDRepeat(String idCard, String role) {
        if (idCard == null || idCard.trim().isEmpty()) {
            return ActionResult.fail("身份证号不能为空");
        }
        String normalizedId = idCard.trim();
        int repeatCount = 0;
        if ("doctor".equals(role)) {
            repeatCount = doctorMapper.countByIdCard(normalizedId);
        } else if ("patient".equals(role)) {
            repeatCount = patientMapper.countByIdCard(normalizedId);
        } else {
            // 未指定角色时，在医生和患者表中都查（全局去重）
            repeatCount = doctorMapper.countByIdCard(normalizedId) + patientMapper.countByIdCard(normalizedId);
        }
        return repeatCount > 0 ? ActionResult.fail("该身份证号已注册") : ActionResult.ok("ID可用");
    }

    /**
     * 创建患者账户 —— 在一个事务中完成患者基础信息插入和账户凭证插入。
     *
     * 业务流程：
     * 1. 调用 validateCommonRegisterInfo 做通用注册信息校验（必填、格式、密码一致性、身份证唯一性）
     * 2. 构建 Patient 实体并插入 patient 表，数据库自动生成 patientId
     * 3. 根据 patientId 生成登录用户名（格式：p + 6位数字，如 p000042）
     * 4. 检查生成的用户名是否冲突（理论上不可能，但做防御性编程）
     * 5. 构建 PatientAccount 实体并插入，初始状态为"未登录"
     *
     * @param dto 注册请求数据，包含：姓名、年龄、性别、联系方式、身份证号、密码、确认密码
     * @return ActionResult
     *         - 成功：返回生成的用户名和患者ID，前端展示给用户
     *         - 失败：返回具体校验失败的字段和原因
     *
     * 事务说明：@Transactional 确保 patient 和 patient_account 两张表要么同时写入成功要么同时回滚
     */
    @Transactional
    public ActionResult createPatientAccount(RegisterDTO dto) {
        // 第一步：通用信息校验（非空、格式、密码匹配、身份证唯一性）
        ActionResult baseCheck = validateCommonRegisterInfo(dto, "patient");
        if (!baseCheck.isSuccess()) return baseCheck;

        // 第二步：创建患者基础信息
        Patient patient = new Patient();
        patient.setName(dto.getName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender());
        patient.setContact(dto.getContact().trim());
        patient.setIdCard(dto.getIdCard().trim());
        patientMapper.insert(patient);  // MyBatis-Plus 插入后自动回填 patientId

        // 第三步：生成登录用户名并做防御性冲突检查
        String username = formatPatientUsername(patient.getPatientId());
        if (patientAccountMapper.getByUsername(username) != null) {
            // 用户名冲突属于异常情况，标记事务回滚
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("患者登录账号已存在，请联系管理员处理");
        }

        // 第四步：创建患者登录账户凭证
        PatientAccount account = new PatientAccount();
        account.setPatientId(patient.getPatientId());
        account.setUsername(username);
        account.setPassword(dto.getPassword());
        account.setLoginStatus("未登录");
        patientAccountMapper.insert(account);

        return ActionResult.ok("注册成功！您的账号是：" + username,
                Map.of("patientId", patient.getPatientId(), "username", username));
    }

    /**
     * 创建医生账户 —— 在一个事务中完成医生基础信息插入、账户凭证插入。
     *
     * 与创建患者账户的差异：
     * - 需要额外的科室验证（verifyDoctor），确保所选科室存在
     * - 医生账户需要关联 departmentId
     * - 用户名格式不同（dc + 6位数字，如 dc000003）
     *
     * @param dto 注册请求数据，包含：姓名、年龄、性别、联系方式、身份证号、密码、确认密码、科室ID
     * @return ActionResult
     *         - 成功：返回生成的用户名和医生ID
     *         - 失败：返回具体校验失败的字段和原因
     *
     * 事务说明：@Transactional 确保 doctor 和 doctor_account 两张表要么同时写入成功要么同时回滚
     */
    @Transactional
    public ActionResult createDoctorAccount(RegisterDTO dto) {
        // 第一步：通用信息校验
        ActionResult baseCheck = validateCommonRegisterInfo(dto, "doctor");
        if (!baseCheck.isSuccess()) return baseCheck;

        // 第二步：医生特有的科室验证
        ActionResult verifyResult = verifyDoctor(dto);
        if (!verifyResult.isSuccess()) return verifyResult;

        // 第三步：创建医生基础信息
        Doctor doctor = new Doctor();
        doctor.setName(dto.getName().trim());
        doctor.setAge(dto.getAge());
        doctor.setGender(dto.getGender());
        doctor.setContact(dto.getContact().trim());
        doctor.setIdCard(dto.getIdCard().trim());
        doctor.setDepartmentId(dto.getDepartmentId());
        doctorMapper.insert(doctor);

        // 第四步：生成登录用户名并做防御性冲突检查
        String username = formatDoctorUsername(doctor.getDoctorId());
        if (doctorAccountMapper.getByUsername(username) != null) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("医生登录账号已存在，请联系管理员处理");
        }

        // 第五步：创建医生登录账户凭证
        DoctorAccount account = new DoctorAccount();
        account.setDoctorId(doctor.getDoctorId());
        account.setUsername(username);
        account.setPassword(dto.getPassword());
        account.setLoginStatus("未登录");
        doctorAccountMapper.insert(account);

        return ActionResult.ok("注册成功！您的账号是：" + username,
                Map.of("doctorId", doctor.getDoctorId(), "username", username));
    }

    /**
     * 验证医生注册附加信息 —— 医生注册时需要额外验证科室是否有效。
     *
     * 业务规则：医生必须归属于一个已存在的科室，防止挂靠到不存在的科室。
     *
     * @param dto 注册请求数据（主要使用其中的 departmentId 字段）
     * @return ActionResult
     *         - 成功：科室存在且在 department 表中有效
     *         - 失败："请选择科室"（departmentId 为空）或 "所选科室不存在"
     */
    public ActionResult verifyDoctor(RegisterDTO dto) {
        if (dto.getDepartmentId() == null) {
            return ActionResult.fail("请选择科室");
        }
        Department dept = departmentMapper.selectById(dto.getDepartmentId());
        if (dept == null) {
            return ActionResult.fail("所选科室不存在");
        }
        return ActionResult.ok("验证通过");
    }

    /**
     * 通用注册信息校验 —— 统一处理患者和医生共有的注册校验规则。
     *
     * 校验项（按顺序执行，任一失败即返回）：
     * 1. dto 非空检查
     * 2. 所有必填字段的非空检查（姓名、身份证号、性别、年龄、联系方式、密码）
     * 3. 身份证号格式校验：必须为18位（数字或末位 X/x）
     * 4. 年龄范围校验：1 到 120 之间
     * 5. 密码一致性校验：password 必须等于 confirmPassword
     * 6. 密码强度校验：调用 verifyPasswordStrength
     * 7. 身份证唯一性校验：调用 checkIDRepeat
     *
     * @param dto  注册请求数据
     * @param role 注册角色（"doctor" 或 "patient"），用于身份证重复检查时确定查哪张表
     * @return ActionResult 综合校验结果
     *
     * 设计考量：将患者和医生共有的校验逻辑集中在此处，避免在两个 create 方法中重复。
     *          一旦注册规则发生变化（如修改年龄上限），只需修改此方法一处即可。
     */
    private ActionResult validateCommonRegisterInfo(RegisterDTO dto, String role) {
        if (dto == null) return ActionResult.fail("注册信息不能为空");
        // 所有必填字段的空白检查
        if (isBlank(dto.getName()) || isBlank(dto.getIdCard()) || isBlank(dto.getGender())
                || dto.getAge() == null || isBlank(dto.getContact()) || isBlank(dto.getPassword())) {
            return ActionResult.fail("信息不允许为空");
        }
        // 身份证号格式：18位，只允许数字，末位可以是 X 或 x
        if (!dto.getIdCard().trim().matches("^[0-9Xx]{18}$")) {
            return ActionResult.fail("身份证号必须为18位数字或末位X");
        }
        // 年龄合理范围：1-120岁
        if (dto.getAge() <= 0 || dto.getAge() > 120) {
            return ActionResult.fail("年龄范围不正确");
        }
        // 两次密码必须一致
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            return ActionResult.fail("两次密码不一致");
        }
        // 密码强度 >= 6位
        ActionResult passwordCheck = verifyPasswordStrength(dto.getPassword());
        if (!passwordCheck.isSuccess()) return passwordCheck;
        // 身份证号唯一性（根据 role 在对应表中查重）
        return checkIDRepeat(dto.getIdCard(), role);
    }

    /**
     * 格式化医生用户名 —— 将数据库自增ID转换为系统内部使用的登录用户名。
     *
     * 格式规则：前缀 "dc" + 6位零填充数字
     * 示例：doctorId=3 → "dc000003"
     *
     * @param doctorId 医生基础信息ID（数据库自增主键）
     * @return String 格式化后的登录用户名
     */
    private String formatDoctorUsername(Long doctorId) {
        return "dc" + String.format("%06d", doctorId);
    }

    /**
     * 格式化患者用户名 —— 将数据库自增ID转换为系统内部使用的登录用户名。
     *
     * 格式规则：前缀 "p" + 6位零填充数字
     * 示例：patientId=42 → "p000042"
     *
     * @param patientId 患者基础信息ID（数据库自增主键）
     * @return String 格式化后的登录用户名
     */
    private String formatPatientUsername(Long patientId) {
        return "p" + String.format("%06d", patientId);
    }

    /**
     * 字符串空白判断 —— 工具方法，判断字符串是否为 null 或去空格后为空字符串。
     *
     * @param value 待判断的字符串
     * @return true：为空或纯空白字符串；false：有实际内容
     */
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
