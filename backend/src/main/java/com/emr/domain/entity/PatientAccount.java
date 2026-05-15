package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 病人账户 (文档 图39: PatientAccount)
 * 属性: accountId, patientId, username, password, loginStatus
 * 方法: verifyPassword, resetPassword, updateLoginStatus
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("p_account")
public class PatientAccount {
    @TableId(type = IdType.AUTO)
    private Long accountId;

    @TableField("patient_id")
    private Long patientId;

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
