package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 医生账户 (文档 图39: DoctorAccount)
 * 属性: accountId, doctorId, username, password, loginStatus
 * 方法: verifyPassword, resetPassword, updateLoginStatus
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("d_account")
public class DoctorAccount {
    @TableId(type = IdType.AUTO)
    private Long accountId;

    @TableField("doctor_id")
    private Long doctorId;

    private String username;
    private String password;

    @TableField("login_status")
    private String loginStatus;

    public boolean verifyPassword(String inputPassword) {
        return this.password != null && this.password.equals(inputPassword);
    }

    public void resetPassword(String oldPassword, String newPassword) {
        if (verifyPassword(oldPassword)) {
            this.password = newPassword;
        }
    }

    public void updateLoginStatus(String status) {
        this.loginStatus = status;
    }
}
