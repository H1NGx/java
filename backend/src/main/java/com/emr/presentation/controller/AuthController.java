package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.application.dto.LoginDTO;
import com.emr.application.dto.RegisterDTO;
import com.emr.application.service.LoginController;
import com.emr.application.service.RegisterController;
import com.emr.domain.entity.AdminAccount;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.Nurse;
import com.emr.domain.entity.Patient;
import com.emr.infrastructure.mapper.AdminAccountMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.NurseMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST API - 认证（登录/注册/登出）
 * 对应文档 图6 登录、图35/36 注册、图5 登出
 *
 * 本控制器负责处理所有用户角色的身份认证相关操作，包括：
 * 1. 各角色登录（医生、患者、管理员、护士/药房员工）
 * 2. 患者自主注册
 * 3. 用户登出
 * 4. 公共信息查询（科室列表、医生列表、当前用户信息）
 *
 * 请求基础路径: /api/auth
 * 所有登录接口成功后会将用户信息存入 HttpSession
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final LoginController loginController;
    private final RegisterController registerController;
    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final NurseMapper nurseMapper;
    private final PatientMapper patientMapper;
    private final AdminAccountMapper adminAccountMapper;

    /**
     * 医生登录接口
     * POST /api/auth/doctor/login
     *
     * 请求体 (JSON):
     *   - username: 医生登录账号（dc开头的8位账号，如dc000001）
     *   - password: 登录密码
     *
     * 业务流程:
     *   1. 设置角色为"doctor"
     *   2. 调用LoginController验证账号密码
     *   3. 验证通过后将doctorId、role等信息写入HttpSession
     *
     * 响应: ActionResult
     *   成功时 payload 包含 user 对象和 role="doctor"
     */
    @PostMapping("/doctor/login")
    public ActionResult doctorLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("doctor");
        ActionResult result = loginController.verifyLoginInfo(dto);
        applyLoginSession(result, session);
        return result;
    }

    /**
     * 患者登录接口
     * POST /api/auth/patient/login
     *
     * 请求体 (JSON):
     *   - username: 患者登录账号（p开头的7位账号，如p000001）
     *   - password: 登录密码
     *
     * 业务流程:
     *   1. 设置角色为"patient"
     *   2. 调用LoginController验证账号密码
     *   3. 验证通过后将patientId、role等信息写入HttpSession
     *
     * 响应: ActionResult
     *   成功时 payload 包含 user 对象和 role="patient"
     */
    @PostMapping("/patient/login")
    public ActionResult patientLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("patient");
        ActionResult result = loginController.verifyLoginInfo(dto);
        applyLoginSession(result, session);
        return result;
    }

    /**
     * 管理员登录接口
     * POST /api/auth/admin/login
     *
     * 请求体 (JSON):
     *   - username: 管理员登录账号
     *   - password: 登录密码
     *
     * 业务流程:
     *   1. 设置角色为"admin"
     *   2. 调用LoginController验证账号密码
     *   3. 验证通过后将accountId、role等信息写入HttpSession
     *
     * 响应: ActionResult
     *   成功时 payload 包含 user 对象和 role="admin"
     */
    @PostMapping("/admin/login")
    public ActionResult adminLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("admin");
        ActionResult result = loginController.verifyLoginInfo(dto);
        applyLoginSession(result, session);
        return result;
    }

    /**
     * 护士/药房员工登录接口
     * POST /api/auth/staff/login
     *
     * 请求体 (JSON):
     *   - username: 护士登录账号（nur开头的9位账号，如nur000001）
     *   - password: 登录密码
     *
     * 业务流程:
     *   1. 设置角色为"staff"
     *   2. 调用LoginController.verifyStaff()进行专门的员工验证
     *   3. 验证通过后将nurseId、role等信息写入HttpSession
     *   注意: 药房员工没有独立账号表，目前此接口仅支持护士账号登录
     *
     * 响应: ActionResult
     *   成功时 payload 包含 user 对象和 role="nurse"
     */
    @PostMapping("/staff/login")
    public ActionResult staffLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("staff");
        ActionResult result = loginController.verifyStaff(dto);
        applyLoginSession(result, session);
        return result;
    }

    /**
     * 患者自主注册接口
     * POST /api/auth/patient/register
     *
     * 请求体 (JSON):
     *   - username: 患者登录账号（系统自动生成格式为p+6位数字）
     *   - password: 登录密码
     *   - name: 患者姓名（必填）
     *   - age: 年龄
     *   - gender: 性别（男/女）
     *   - contact: 联系方式
     *   - idCard: 身份证号（必填，用于唯一标识）
     *
     * 业务流程:
     *   1. 调用RegisterController创建患者账户和患者个人信息
     *   2. 系统自动创建患者记录和关联的登录账号
     *   3. 身份证号唯一性校验
     *
     * 响应: ActionResult
     *   成功时返回注册成功消息
     *   失败时返回具体失败原因（如身份证号已存在、用户名已存在等）
     */
    @PostMapping("/patient/register")
    public ActionResult patientRegister(@RequestBody RegisterDTO dto) {
        return registerController.createPatientAccount(dto);
    }

    /**
     * 医生注册接口（禁用）
     * POST /api/auth/doctor/register
     *
     * 设计说明:
     *   医生账号不能自主注册，必须由系统管理员在后台统一创建。
     *   这是出于医疗信息系统的安全性考虑，确保医生身份的可信性和可管理性。
     *
     * 响应: ActionResult.fail
     *   固定返回提示信息，引导用户联系管理员
     */
    @PostMapping("/doctor/register")
    public ActionResult doctorRegister(@RequestBody RegisterDTO dto) {
        return ActionResult.fail("医生账号由系统管理员统一创建，请联系管理员开通账号");
    }

    /**
     * 用户登出接口
     * POST /api/auth/logout
     *
     * 请求参数: 无（从HttpSession中获取当前用户信息）
     *
     * 业务流程:
     *   1. 从Session中获取当前用户的role和userId
     *   2. 调用LoginController.updateLoginStatus()将用户登录状态更新为"未登录"
     *   3. 调用session.invalidate()销毁当前会话，清除所有Session数据
     *
     * 响应: ActionResult
     *   成功时返回 "已登出"
     */
    @PostMapping("/logout")
    public ActionResult logout(HttpSession session) {
        String role = (String) session.getAttribute("role");
        Long userId = (Long) session.getAttribute("userId");
        if (userId != null && role != null) {
            loginController.updateLoginStatus(userId, role, "未登录");
        }
        session.invalidate();
        return ActionResult.ok("已登出");
    }

    /**
     * 获取科室列表（公共接口，无需登录）
     * GET /api/auth/departments
     *
     * 请求参数: 无
     *
     * 业务流程:
     *   直接查询department表所有记录，返回完整科室列表
     *   供前端预约挂号、注册时选择科室使用
     *
     * 响应: List<Department>
     *   包含所有科室的 id、name、location、contact 等信息
     */
    @GetMapping("/departments")
    public List<Department> getDepartments() {
        return departmentMapper.selectList(null);
    }

    /**
     * 获取医生列表（公共接口，无需登录）
     * GET /api/auth/doctors
     *
     * 请求参数:
     *   - departmentId (可选): 科室ID，传入时只返回该科室下的医生列表
     *
     * 业务流程:
     *   1. 如果传入departmentId，直接查询该科室下的所有医生
     *   2. 如果未传入departmentId，遍历所有科室并聚合各科室的医生列表
     *
     * 响应: List<Doctor>
     *   包含医生的 id、name、departmentId、gender、contact 等基本信息
     */
    @GetMapping("/doctors")
    public List<Doctor> getDoctors(@RequestParam(required = false) Long departmentId) {
        if (departmentId != null) {
            return doctorMapper.getDoctorsByDeptId(departmentId);
        }
        return departmentMapper.selectList(null).stream()
                .flatMap(department -> doctorMapper.getDoctorsByDeptId(department.getDepartmentId()).stream())
                .toList();
    }

    /**
     * 获取当前登录用户信息
     * GET /api/auth/user/info
     *
     * 请求参数: 无（从HttpSession中获取认证信息）
     *
     * 业务流程:
     *   1. 从Session中获取userId和role
     *   2. 根据role分别查询对应的用户表（Doctor/Nurse/Patient/AdminAccount）
     *   3. 返回用户完整信息和角色标识
     *   4. 若未登录或角色未知则返回错误
     *
     * 响应: ActionResult
     *   成功时 payload 包含:
     *     - user: 当前用户完整信息对象
     *     - role: 角色标识（"doctor"/"nurse"/"patient"/"admin"）
     *   失败时返回 "未登录" 或 "用户角色不正确"
     */
    @GetMapping("/user/info")
    public ActionResult getUserInfo(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        String role = (String) session.getAttribute("role");
        if (userId == null || role == null) return ActionResult.fail("未登录");
        if ("doctor".equals(role)) {
            Doctor doctor = doctorMapper.getByDoctorId(userId);
            return ActionResult.ok("ok", Map.of("user", doctor, "role", "doctor"));
        } else if ("nurse".equals(role)) {
            Nurse nurse = nurseMapper.getByNurseId(userId);
            return ActionResult.ok("ok", Map.of("user", nurse, "role", "nurse"));
        } else if ("patient".equals(role)) {
            Patient patient = patientMapper.getByPatientId(userId);
            return ActionResult.ok("ok", Map.of("user", patient, "role", "patient"));
        } else if ("admin".equals(role)) {
            AdminAccount admin = adminAccountMapper.selectById(userId);
            return ActionResult.ok("ok", Map.of("user", admin, "role", "admin"));
        }
        return ActionResult.fail("用户角色不正确");
    }

    /**
     * 登录成功后将会话信息写入HttpSession
     *
     * 根据登录返回结果中的角色类型，将对应的用户ID和角色标识写入Session:
     *   - doctor角色: 写入 userId=doctorId, role="doctor", doctorUserId
     *   - nurse角色:  写入 userId=nurseId, role="nurse", nurseUserId
     *   - patient角色: 写入 userId=patientId, role="patient", patientUserId
     *   - admin角色:  写入 userId=accountId, role="admin", adminUserId
     *
     * @param result  登录验证结果，需包含user对象和role标识
     * @param session 当前HTTP会话对象
     */
    private void applyLoginSession(ActionResult result, HttpSession session) {
        if (!result.isSuccess() || result.getPayload() == null) return;
        Object user = result.getPayload().get("user");
        String role = (String) result.getPayload().get("role");
        if ("doctor".equals(role) && user instanceof Doctor doctor) {
            session.setAttribute("userId", doctor.getDoctorId());
            session.setAttribute("role", "doctor");
            session.setAttribute("doctorUserId", doctor.getDoctorId());
        } else if ("nurse".equals(role) && user instanceof Nurse nurse) {
            session.setAttribute("userId", nurse.getNurseId());
            session.setAttribute("role", "nurse");
            session.setAttribute("nurseUserId", nurse.getNurseId());
        } else if ("patient".equals(role) && user instanceof Patient patient) {
            session.setAttribute("userId", patient.getPatientId());
            session.setAttribute("role", "patient");
            session.setAttribute("patientUserId", patient.getPatientId());
        } else if ("admin".equals(role) && user instanceof AdminAccount admin) {
            session.setAttribute("userId", admin.getAccountId());
            session.setAttribute("role", "admin");
            session.setAttribute("adminUserId", admin.getAccountId());
        }
    }
}
