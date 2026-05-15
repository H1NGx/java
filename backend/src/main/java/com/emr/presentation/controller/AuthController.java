package com.emr.presentation.controller;

import com.emr.application.dto.*;
import com.emr.application.service.LoginController;
import com.emr.application.service.RegisterController;
import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * REST API - 认证 (登录/注册/登出)
 * 对应文档 图26 登录, 图35/36 注册, 图25 登出
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final LoginController loginController;
    private final RegisterController registerController;
    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final PatientMapper patientMapper;
    private final AdminAccountMapper adminAccountMapper;

    @PostMapping("/doctor/login")
    public ActionResult doctorLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("doctor");
        ActionResult result = loginController.verifyLoginInfo(dto);
        if (result.isSuccess()) {
            session.setAttribute("userId", ((Doctor) result.getPayload().get("user")).getDoctorId());
            session.setAttribute("role", "doctor");
            session.setAttribute("doctorUserId", ((Doctor) result.getPayload().get("user")).getDoctorId());
        }
        return result;
    }

    @PostMapping("/patient/login")
    public ActionResult patientLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("patient");
        ActionResult result = loginController.verifyLoginInfo(dto);
        if (result.isSuccess()) {
            session.setAttribute("userId", ((Patient) result.getPayload().get("user")).getPatientId());
            session.setAttribute("role", "patient");
            session.setAttribute("patientUserId", ((Patient) result.getPayload().get("user")).getPatientId());
        }
        return result;
    }

    @PostMapping("/admin/login")
    public ActionResult adminLogin(@RequestBody LoginDTO dto, HttpSession session) {
        dto.setRole("admin");
        ActionResult result = loginController.verifyLoginInfo(dto);
        if (result.isSuccess()) {
            session.setAttribute("userId", ((AdminAccount) result.getPayload().get("user")).getAccountId());
            session.setAttribute("role", "admin");
            session.setAttribute("adminUserId", ((AdminAccount) result.getPayload().get("user")).getAccountId());
        }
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
        } else if ("patient".equals(role)) {
            Patient patient = patientMapper.getByPatientId(userId);
            return ActionResult.ok("ok", Map.of("user", patient, "role", "patient"));
        } else if ("admin".equals(role)) {
            AdminAccount admin = adminAccountMapper.selectById(userId);
            return ActionResult.ok("ok", Map.of("user", admin, "role", "admin"));
        }
        return ActionResult.fail("用户角色不正确");
    }
}
