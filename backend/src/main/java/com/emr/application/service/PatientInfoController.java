package com.emr.application.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.infrastructure.mapper.AppointmentMapper;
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

        appointmentMapper.update(null, new UpdateWrapper<Appointment>()
                .eq("patient_id", patientId)
                .in("status", "待就诊", "已签到")
                .set("status", "已取消"));
        patientAccountMapper.deleteById(account.getAccountId());

        return ActionResult.ok("账号注销成功，历史医疗记录已保留");
    }

    public boolean verifyPassword(PatientAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
