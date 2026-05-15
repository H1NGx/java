package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 医生信息控制类 (文档 图31 修改个人信息, 图44)
 * 方法: verifyPassword, deleteAccount, updateUserInfo
 */
@Service
@RequiredArgsConstructor
public class DoctorInfoController {

    private final DoctorMapper doctorMapper;
    private final DoctorAccountMapper doctorAccountMapper;

    /**
     * 图31: getUpdatedInfo → verifyPassword → updateUserInfo / resetPassword
     */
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

    /**
     * 图38: ShowConfirmWindow → cancelAccount → verifyPassword → deleteAccount → deleteUser
     */
    @Transactional
    public ActionResult deleteAccount(Long doctorId, String password) {
        DoctorAccount account = doctorAccountMapper.getByDoctorId(doctorId);
        if (account == null) return ActionResult.fail("账户不存在");

        if (!verifyPassword(account, password)) {
            return ActionResult.fail("密码验证失败");
        }

        doctorAccountMapper.deleteById(account.getAccountId());
        doctorMapper.deleteById(doctorId);
        return ActionResult.ok("账号注销成功");
    }

    public boolean verifyPassword(DoctorAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
