package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 病人信息控制类 (文档 图32 修改个人信息, 图44)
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

    /**
     * 图32: getUpdateInfo → verifyPassword → updateUserInfo / resetPassword
     */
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

    /**
     * 图37: ShowConfirmWindow → cancelAccount → verifyPassword → delete(accountId) → deleteUser
     */
    @Transactional
    public ActionResult deleteAccount(Long patientId, String password) {
        PatientAccount account = patientAccountMapper.getByPatientId(patientId);
        if (account == null) return ActionResult.fail("账户不存在");

        if (!verifyPassword(account, password)) {
            return ActionResult.fail("密码验证失败");
        }

        // Cascade delete (图37: delete account → delete user)
        orderDetailMapper.deleteByOrderId(
                medicationOrderMapper.getOrderByPatientId(patientId)
                        .stream().map(MedicationOrder::getOrderId).findFirst().orElse(null));
        medicationOrderMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<MedicationOrder>()
                .eq("patient_id", patientId));
        medicalRecordMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<MedicalRecord>()
                .eq("patient_id", patientId));
        appointmentMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Appointment>()
                .eq("patient_id", patientId));
        admissionRecordMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AdmissionRecord>()
                .eq("patient_id", patientId));
        patientAccountMapper.deleteById(account.getAccountId());
        patientMapper.deleteById(patientId);

        return ActionResult.ok("账号注销成功");
    }

    public boolean verifyPassword(PatientAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
