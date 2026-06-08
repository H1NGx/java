package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理员账户实体类
 * <p>
 * 对应数据库表 admin_account，存储系统管理员的登录认证信息。
 * 管理员拥有最高权限，可以管理系统基础数据、查看运行数据总览、
 * 管理各种账户和用户信息。
 * <p>
 * 核心属性: accountId（主键）, username, password, name, loginStatus
 * <p>
 * 业务方法: verifyPassword（验证密码）, updateLoginStatus（更新登录状态）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("admin_account")
public class AdminAccount {

    /**
     * 账户主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long accountId;

    /**
     * 登录用户名
     */
    private String username;

    /**
     * 登录密码（实际存储应为加密后的密码）
     */
    private String password;

    /**
     * 管理员姓名
     */
    private String name;

    /**
     * 登录状态（如：在线、离线）
     */
    @TableField("login_status")
    private String loginStatus;

    /**
     * 验证密码是否正确
     * <p>
     * 将用户输入的密码与数据库中存储的密码进行比对。
     *
     * @param inputPassword 用户输入的明文密码
     * @return true 密码匹配；false 密码不匹配或为空
     */
    public boolean verifyPassword(String inputPassword) {
        return this.password != null && this.password.equals(inputPassword);
    }

    /**
     * 更新登录状态
     * <p>
     * 管理员登录/登出时更新账户状态。
     *
     * @param status 新的登录状态（如：在线、离线）
     */
    public void updateLoginStatus(String status) {
        this.loginStatus = status;
    }
}
