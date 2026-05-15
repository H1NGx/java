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
 * 登录控制类（文档 图6 登录顺序图、图34 边界类图）
 * 方法: verifyLoginInfo, getBaseInfo, updateLoginStatus
 */
@Service
@RequiredArgsConstructor
public class LoginController {

    private final DoctorAccountMapper doctorAccountMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final NurseAccountMapper nurseAccountMapper;
    private final AdminAccountMapper adminAccountMapper;
    private final DoctorMapper doctorMapper;
    private final PatientMapper patientMapper;
    private final NurseMapper nurseMapper;

    /**
     * 图6: getLoginInfo() -> verifyPassword() -> getUserBaseInfo() -> updateLoginStatus()
     */
    public ActionResult verifyLoginInfo(LoginDTO dto) {
        ActionResult baseCheck = normalizeLoginDTO(dto);
        if (!baseCheck.isSuccess()) return baseCheck;

        return switch (dto.getRole()) {
            case "admin" -> verifyAdmin(dto);
            case "doctor" -> verifyDoctor(dto);
            case "nurse" -> verifyNurse(dto);
            case "patient" -> verifyPatient(dto);
            case "staff" -> verifyStaff(dto);
            default -> ActionResult.fail("用户角色不正确");
        };
    }

    public ActionResult verifyStaff(LoginDTO dto) {
        ActionResult baseCheck = normalizeLoginDTO(dto);
        if (!baseCheck.isSuccess()) return baseCheck;

        AdminAccount adminAccount = adminAccountMapper.getByUsername(dto.getUsername());
        if (adminAccount != null) {
            return verifyAdmin(dto);
        }

        DoctorAccount doctorAccount = doctorAccountMapper.getByUsername(dto.getUsername());
        if (doctorAccount != null) {
            return verifyDoctor(dto);
        }

        NurseAccount nurseAccount = nurseAccountMapper.getByUsername(dto.getUsername());
        if (nurseAccount != null) {
            return verifyNurse(dto);
        }

        return ActionResult.fail("医护账号不存在，请确认账号是否为管理员、医生或护士账号");
    }

    public Object getBaseInfo(Long userId, String role) {
        if ("doctor".equals(role)) {
            return doctorMapper.getByDoctorId(userId);
        } else if ("patient".equals(role)) {
            return patientMapper.getByPatientId(userId);
        } else if ("nurse".equals(role)) {
            return nurseMapper.getByNurseId(userId);
        } else {
            return adminAccountMapper.selectById(userId);
        }
    }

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

    private ActionResult verifyAdmin(LoginDTO dto) {
        AdminAccount account = adminAccountMapper.getByUsername(dto.getUsername());
        if (account == null) return ActionResult.fail("用户不存在");
        if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
        account.updateLoginStatus("已登录");
        adminAccountMapper.updateLoginStatus(account.getAccountId(), "已登录");
        return ActionResult.ok("登录成功", Map.of("user", account, "role", "admin"));
    }

    private ActionResult verifyDoctor(LoginDTO dto) {
        DoctorAccount account = doctorAccountMapper.getByUsername(dto.getUsername());
        if (account == null) return ActionResult.fail("用户不存在");
        if (!account.verifyPassword(dto.getPassword())) return ActionResult.fail("密码错误");
        Doctor doctor = doctorMapper.getByDoctorId(account.getDoctorId());
        if (doctor == null) return ActionResult.fail("医生基础信息不存在");
        account.updateLoginStatus("已登录");
        doctorAccountMapper.updateLoginStatus(account.getDoctorId(), "已登录");
        return ActionResult.ok("登录成功", Map.of("user", doctor, "role", "doctor"));
    }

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
