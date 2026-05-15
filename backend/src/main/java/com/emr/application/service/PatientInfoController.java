package com.emr.application.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PatientAccountMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 病人信息控制类 (任务书修改个人信息/注销账户活动图)
 * 方法: verifyPassword, deleteAccount, updateUserInfo
 */
@Service
@RequiredArgsConstructor
public class PatientInfoController {

    private final PatientMapper patientMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final AdmissionRecordMapper admissionRecordMapper;

    @Transactional
    public ActionResult updateUserInfo(Long patientId, String newContact, String oldPassword, String newPassword) {
        Patient patient = patientMapper.getByPatientId(patientId);
        if (patient == null) return ActionResult.fail("患者信息不存在");

        if (newContact != null && !newContact.trim().isEmpty()) {
            patient.setContact(newContact.trim());
            patientMapper.updateById(patient);
        }

        if (newPassword != null && !newPassword.trim().isEmpty()) {
            PatientAccount account = patientAccountMapper.getByPatientId(patientId);
            if (account == null) return ActionResult.fail("账户信息不存在");
            if (!verifyPassword(account, oldPassword)) {
                return ActionResult.fail("原密码错误");
            }
            account.resetPassword(oldPassword, newPassword);
            patientAccountMapper.updateById(account);
        }

        return ActionResult.ok("个人信息修改成功");
    }

    @Transactional
    public ActionResult deleteAccount(Long patientId, String password) {
        PatientAccount account = patientAccountMapper.getByPatientId(patientId);
        if (account == null) return ActionResult.fail("账户不存在");
        if (!verifyPassword(account, password)) return ActionResult.fail("密码验证失败");

        orderDetailMapper.deleteByPatientId(patientId);
        medicationOrderMapper.deleteByPatientId(patientId);
        medicalRecordMapper.delete(new QueryWrapper<MedicalRecord>().eq("patient_id", patientId));
        admissionRecordMapper.delete(new QueryWrapper<AdmissionRecord>().eq("patient_id", patientId));
        appointmentMapper.delete(new QueryWrapper<Appointment>().eq("patient_id", patientId));
        patientAccountMapper.deleteById(account.getAccountId());
        patientMapper.deleteById(patientId);

        return ActionResult.ok("账号注销成功");
    }

    public boolean verifyPassword(PatientAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
