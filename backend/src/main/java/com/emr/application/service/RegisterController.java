package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 注册控制类 (文档 图35/36 注册顺序图, 图44 边界类图)
 * 方法: verifyPasswordStrength, checkIDRepeat, createPatientAccount, createDoctorAccount, verifyDoctor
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
        // In a real implementation, query the DB for duplicate id_card
        return ActionResult.ok("ID可用");
    }

    @Transactional
    public ActionResult createPatientAccount(RegisterDTO dto) {
        if (dto.getName() == null || dto.getIdCard() == null || dto.getPassword() == null) {
            return ActionResult.fail("信息不允许为空");
        }
        if (dto.getIdCard().length() != 18) {
            return ActionResult.fail("身份证号必须为18位");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            return ActionResult.fail("两次密码不一致");
        }

        Patient patient = new Patient();
        patient.setName(dto.getName());
        patient.setAge(dto.getAge());
        patient.setGender(dto.getGender());
        patient.setContact(dto.getContact());
        patient.setIdCard(dto.getIdCard());
        patientMapper.insert(patient);

        PatientAccount account = new PatientAccount();
        account.setPatientId(patient.getPatientId());
        account.setUsername(String.valueOf(patient.getPatientId()));
        account.setPassword(dto.getPassword());
        account.setLoginStatus("未登录");
        patientAccountMapper.insert(account);

        return ActionResult.ok("注册成功！您的账号是：" + patient.getPatientId(),
                Map.of("patientId", patient.getPatientId()));
    }

    @Transactional
    public ActionResult createDoctorAccount(RegisterDTO dto) {
        if (dto.getName() == null || dto.getIdCard() == null || dto.getPassword() == null) {
            return ActionResult.fail("信息不允许为空");
        }
        if (dto.getIdCard().length() != 18) {
            return ActionResult.fail("身份证号必须为18位");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            return ActionResult.fail("两次密码不一致");
        }

        ActionResult verifyResult = verifyDoctor(dto);
        if (!verifyResult.isSuccess()) return verifyResult;

        Doctor doctor = new Doctor();
        doctor.setName(dto.getName());
        doctor.setAge(dto.getAge());
        doctor.setGender(dto.getGender());
        doctor.setContact(dto.getContact());
        doctor.setIdCard(dto.getIdCard());
        doctor.setDepartmentId(dto.getDepartmentId());
        doctorMapper.insert(doctor);

        DoctorAccount account = new DoctorAccount();
        account.setDoctorId(doctor.getDoctorId());
        account.setUsername(String.valueOf(doctor.getDoctorId()));
        account.setPassword(dto.getPassword());
        account.setLoginStatus("未登录");
        doctorAccountMapper.insert(account);

        return ActionResult.ok("注册成功！您的账号是：" + doctor.getDoctorId(),
                Map.of("doctorId", doctor.getDoctorId()));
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
}
