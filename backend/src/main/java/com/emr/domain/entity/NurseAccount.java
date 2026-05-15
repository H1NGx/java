package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("n_account")
public class NurseAccount {
    @TableId(type = IdType.AUTO)
    private Long accountId;

    @TableField("nurse_id")
    private Long nurseId;

    private String username;
    private String password;

    @TableField("login_status")
    private String loginStatus;

    public boolean verifyPassword(String inputPassword) {
        return this.password != null && this.password.equals(inputPassword);
    }

    public void updateLoginStatus(String status) {
        this.loginStatus = status;
    }
}
