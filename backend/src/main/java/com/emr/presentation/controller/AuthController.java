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

    @PostMapping("/doctor/login")
    public ActionResult doctorLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("doctor");
        ActionResult result = loginController.verifyLoginInfo(dto);
        applyLoginSession(result, session);
        return result;
    }

    @PostMapping("/patient/login")
    public ActionResult patientLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("patient");
        ActionResult result = loginController.verifyLoginInfo(dto);
        applyLoginSession(result, session);
        return result;
    }

    @PostMapping("/admin/login")
    public ActionResult adminLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("admin");
        ActionResult result = loginController.verifyLoginInfo(dto);
        applyLoginSession(result, session);
        return result;
    }

    @PostMapping("/staff/login")
    public ActionResult staffLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("staff");
        ActionResult result = loginController.verifyStaff(dto);
        applyLoginSession(result, session);
        return result;
    }

    @PostMapping("/patient/register")
    public ActionResult patientRegister(@RequestBody RegisterDTO dto) {
        return registerController.createPatientAccount(dto);
    }

    @PostMapping("/doctor/register")
    public ActionResult doctorRegister(@RequestBody RegisterDTO dto) {
        return ActionResult.fail("医生账号由系统管理员统一创建，请联系管理员开通账号");
    }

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

    @GetMapping("/departments")
    public List<Department> getDepartments() {
        return departmentMapper.selectList(null);
    }

    @GetMapping("/doctors")
    public List<Doctor> getDoctors(@RequestParam(required = false) Long departmentId) {
        if (departmentId != null) {
            return doctorMapper.getDoctorsByDeptId(departmentId);
        }
        return doctorMapper.selectList(null);
    }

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

    private void applyLoginSession(ActionResult result, HttpSession session) {
        if (!result.isSuccess() || result.getPayload() == null) return;
        Object user = result.getPayload().get("user");
        String role = (String) result.getPayload().get("role");
        clearLoginSession(session);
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

    private void clearLoginSession(HttpSession session) {
        session.removeAttribute("userId");
        session.removeAttribute("role");
        session.removeAttribute("doctorUserId");
        session.removeAttribute("nurseUserId");
        session.removeAttribute("patientUserId");
        session.removeAttribute("adminUserId");
    }
}
