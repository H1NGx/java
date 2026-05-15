package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理员账户
 * 用于系统维护、基础资料管理和运行数据总览。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("admin_account")
public class AdminAccount {
    @TableId(type = IdType.AUTO)
    private Long accountId;

    private String username;
    private String password;
    private String name;

    @TableField("login_status")
    private String loginStatus;

    public boolean verifyPassword(String inputPassword) {
        return this.password != null && this.password.equals(inputPassword);
    }

    public void updateLoginStatus(String status) {
        this.loginStatus = status;
    }
}
