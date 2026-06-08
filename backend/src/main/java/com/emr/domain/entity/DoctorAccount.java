package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 医生账户实体类
 * <p>
 * 对应数据库表 d_account，存储医生的登录认证信息。
 * 每个医生拥有独立的登录账户，通过 doctorId 与医生信息关联。
 * (文档 图39: DoctorAccount)
 * <p>
 * 核心属性: accountId（主键）, doctorId（关联医生）, username, password, loginStatus
 * <p>
 * 业务方法: verifyPassword（验证密码）, resetPassword（修改密码）,
 *           updateLoginStatus（更新登录状态）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("d_account")
public class DoctorAccount {

    /**
     * 账户主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long accountId;

    /**
     * 关联的医生ID，与 doctors 表关联
     */
    @TableField("doctor_id")
    private Long doctorId;

    /**
     * 登录用户名
     */
    private String username;

    /**
     * 登录密码（实际存储应为加密后的密码）
     */
    private String password;

    /**
     * 登录状态（如：在线、离线、冻结）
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
     * 重置密码
     * <p>
     * 先验证旧密码是否正确，验证通过后才允许修改为新密码。
     *
     * @param oldPassword 旧密码（用于身份验证）
     * @param newPassword 新密码
     */
    public void resetPassword(String oldPassword, String newPassword) {
        if (verifyPassword(oldPassword)) {
            this.password = newPassword;
        }
    }

    /**
     * 更新登录状态
     * <p>
     * 医生登录/登出/被冻结时更新账户状态。
     *
     * @param status 新的登录状态（如：在线、离线、冻结）
     */
    public void updateLoginStatus(String status) {
        this.loginStatus = status;
    }
}
