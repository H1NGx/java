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
 * 注册控制类（任务书注册顺序图、边界/控制类图）
 * 方法: verifyPasswordStrength, checkIDRepeat, createPatientAccount,
 * createDoctorAccount, verifyDoctor
 */
@Service
@RequiredArgsConstructor
public class RegisterController {

    private final PatientMapper patientMapper;
    private final DoctorMapper doctorMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final DoctorAccountMapper doctorAccountMapper;
    private final DepartmentMapper departmentMapper;

    public ActionResult verifyPasswordStrength(String password) {
        if (password == null || password.length() < 6) {
            return ActionResult.fail("密码至少需要6位");
        }
        return ActionResult.ok("密码强度合格");
    }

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
            repeatCount = doctorMapper.countByIdCard(normalizedId) + patientMapper.countByIdCard(normalizedId);
        }
        return repeatCount > 0 ? ActionResult.fail("该身份证号已注册") : ActionResult.ok("ID可用");
    }

    @Transactional
    public ActionResult createPatientAccount(RegisterDTO dto) {
        ActionResult baseCheck = validateCommonRegisterInfo(dto, "patient");
        if (!baseCheck.isSuccess()) return baseCheck;

        Patient patient = new Patient();
        patient.setName(dto.getName().trim());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender());
        patient.setContact(dto.getContact().trim());
        patient.setIdCard(dto.getIdCard().trim());
        patientMapper.insert(patient);

        String username = formatPatientUsername(patient.getPatientId());
        if (patientAccountMapper.getByUsername(username) != null) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("患者登录账号已存在，请联系管理员处理");
        }

        PatientAccount account = new PatientAccount();
        account.setPatientId(patient.getPatientId());
        account.setUsername(username);
        account.setPassword(dto.getPassword());
        account.setLoginStatus("未登录");
        patientAccountMapper.insert(account);

        return ActionResult.ok("注册成功！您的账号是：" + username,
                Map.of("patientId", patient.getPatientId(), "username", username));
    }

    @Transactional
    public ActionResult createDoctorAccount(RegisterDTO dto) {
        ActionResult baseCheck = validateCommonRegisterInfo(dto, "doctor");
        if (!baseCheck.isSuccess()) return baseCheck;

        ActionResult verifyResult = verifyDoctor(dto);
        if (!verifyResult.isSuccess()) return verifyResult;

        Doctor doctor = new Doctor();
        doctor.setName(dto.getName().trim());
        doctor.setAge(dto.getAge());
        doctor.setGender(dto.getGender());
        doctor.setContact(dto.getContact().trim());
        doctor.setIdCard(dto.getIdCard().trim());
        doctor.setDepartmentId(dto.getDepartmentId());
        doctorMapper.insert(doctor);

        String username = formatDoctorUsername(doctor.getDoctorId());
        if (doctorAccountMapper.getByUsername(username) != null) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("医生登录账号已存在，请联系管理员处理");
        }

        DoctorAccount account = new DoctorAccount();
        account.setDoctorId(doctor.getDoctorId());
        account.setUsername(username);
        account.setPassword(dto.getPassword());
        account.setLoginStatus("未登录");
        doctorAccountMapper.insert(account);

        return ActionResult.ok("注册成功！您的账号是：" + username,
                Map.of("doctorId", doctor.getDoctorId(), "username", username));
    }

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

    private ActionResult validateCommonRegisterInfo(RegisterDTO dto, String role) {
        if (dto == null) return ActionResult.fail("注册信息不能为空");
        if (isBlank(dto.getName()) || isBlank(dto.getIdCard()) || isBlank(dto.getGender())
                || dto.getAge() == null || isBlank(dto.getContact()) || isBlank(dto.getPassword())) {
            return ActionResult.fail("信息不允许为空");
        }
        if (!dto.getIdCard().trim().matches("^[0-9Xx]{18}$")) {
            return ActionResult.fail("身份证号必须为18位数字或末位X");
        }
        if (dto.getAge() <= 0 || dto.getAge() > 120) {
            return ActionResult.fail("年龄范围不正确");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            return ActionResult.fail("两次密码不一致");
        }
        ActionResult passwordCheck = verifyPasswordStrength(dto.getPassword());
        if (!passwordCheck.isSuccess()) return passwordCheck;
        return checkIDRepeat(dto.getIdCard(), role);
    }

    private String formatDoctorUsername(Long doctorId) {
        return "dc" + String.format("%06d", doctorId);
    }

    private String formatPatientUsername(Long patientId) {
        return "p" + String.format("%06d", patientId);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
