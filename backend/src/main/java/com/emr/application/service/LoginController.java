package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 登录控制类 (文档 图26 登录顺序图, 图44 边界类图)
 * 方法: verifyLoginInfo, getBaseInfo, updateLoginStatus
 */
@Service
@RequiredArgsConstructor
public class LoginController {

    private final DoctorAccountMapper doctorAccountMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final DoctorMapper doctorMapper;
    private final PatientMapper patientMapper;

    /**
     * 图26: getLoginInfo() → verifyPassword() → getUserBaseInfo() → updateLoginStatus()
     */
    public ActionResult verifyLoginInfo(LoginDTO dto) {
        if (dto.getUsername() == null || dto.getPassword() == null) {
            return ActionResult.fail("用户名或密码不能为空");
        }

        Long userId;
        try {
            userId = Long.parseLong(dto.getUsername());
        } catch (NumberFormatException e) {
            return ActionResult.fail("用户名格式不正确");
        }

        if ("doctor".equals(dto.getRole())) {
            DoctorAccount account = doctorAccountMapper.getByDoctorId(userId);
            if (account == null) return ActionResult.fail("用户不存在");
            if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
            Doctor doctor = doctorMapper.getByDoctorId(userId);
            if (doctor == null) return ActionResult.fail("医生基础信息不存在");
            account.updateLoginStatus("已登录");
            doctorAccountMapper.updateLoginStatus(userId, "已登录");
            return ActionResult.ok("登录成功", Map.of("user", doctor, "role", "doctor"));
        } else if ("patient".equals(dto.getRole())) {
            PatientAccount account = patientAccountMapper.getByPatientId(userId);
            if (account == null) return ActionResult.fail("用户不存在");
            if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
            Patient patient = patientMapper.getByPatientId(userId);
            if (patient == null) return ActionResult.fail("患者基础信息不存在");
            account.updateLoginStatus("已登录");
            patientAccountMapper.updateLoginStatus(userId, "已登录");
            return ActionResult.ok("登录成功", Map.of("user", patient, "role", "patient"));
        } else {
            return ActionResult.fail("用户角色不正确");
        }
    }

    public Object getBaseInfo(Long userId, String role) {
        if ("doctor".equals(role)) {
            return doctorMapper.getByDoctorId(userId);
        } else {
            return patientMapper.getByPatientId(userId);
        }
    }

    public void updateLoginStatus(Long userId, String role, String status) {
        if ("doctor".equals(role)) {
            doctorAccountMapper.updateLoginStatus(userId, status);
        } else {
            patientAccountMapper.updateLoginStatus(userId, status);
        }
    }
}
