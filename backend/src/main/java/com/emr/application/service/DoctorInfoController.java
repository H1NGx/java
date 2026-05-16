package com.emr.application.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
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
    private final AppointmentMapper appointmentMapper;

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

        appointmentMapper.update(null, new UpdateWrapper<Appointment>()
                .eq("doctor_id", doctorId)
                .in("status", "待就诊", "已签到")
                .set("status", "已取消"));
        doctorAccountMapper.deleteById(account.getAccountId());
        return ActionResult.ok("账号注销成功，历史诊疗记录已保留");
    }

    public boolean verifyPassword(DoctorAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
