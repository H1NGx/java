package com.emr.application.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.domain.entity.MedicalRecord;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 医生信息控制类 (任务书修改个人信息/注销账户活动图)
 * 方法: verifyPassword, deleteAccount, updateUserInfo
 */
@Service
@RequiredArgsConstructor
public class DoctorInfoController {

    private final DoctorMapper doctorMapper;
    private final DoctorAccountMapper doctorAccountMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;

    @Transactional
    public ActionResult updateUserInfo(Long doctorId, String newContact, String oldPassword, String newPassword) {
        Doctor doctor = doctorMapper.getByDoctorId(doctorId);
        if (doctor == null) return ActionResult.fail("医生信息不存在");

        if (newContact != null && !newContact.trim().isEmpty()) {
            doctor.setContact(newContact.trim());
            doctorMapper.updateById(doctor);
        }

        if (newPassword != null && !newPassword.trim().isEmpty()) {
            DoctorAccount account = doctorAccountMapper.getByDoctorId(doctorId);
            if (account == null) return ActionResult.fail("账户信息不存在");
            if (!verifyPassword(account, oldPassword)) {
                return ActionResult.fail("原密码错误");
            }
            account.resetPassword(oldPassword, newPassword);
            doctorAccountMapper.updateById(account);
        }

        return ActionResult.ok("个人信息修改成功");
    }

    @Transactional
    public ActionResult deleteAccount(Long doctorId, String password) {
        DoctorAccount account = doctorAccountMapper.getByDoctorId(doctorId);
        if (account == null) return ActionResult.fail("账户不存在");
        if (!verifyPassword(account, password)) return ActionResult.fail("密码验证失败");

        orderDetailMapper.deleteByDoctorId(doctorId);
        medicationOrderMapper.deleteByDoctorId(doctorId);
        medicalRecordMapper.delete(new QueryWrapper<MedicalRecord>().eq("doctor_id", doctorId));
        appointmentMapper.delete(new QueryWrapper<Appointment>().eq("doctor_id", doctorId));
        doctorNurseRelationMapper.deleteByDoctorId(doctorId);
        doctorAccountMapper.deleteById(account.getAccountId());
        doctorMapper.deleteById(doctorId);
        return ActionResult.ok("账号注销成功");
    }

    public boolean verifyPassword(DoctorAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
