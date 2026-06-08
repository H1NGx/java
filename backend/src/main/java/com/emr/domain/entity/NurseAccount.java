package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 护士账户实体类
 * <p>
 * 对应数据库表 n_account，存储护士的登录认证信息。
 * 每个护士拥有独立的登录账户，通过 nurseId 与护士信息关联。
 * <p>
 * 核心属性: accountId（主键）, nurseId（关联护士）, username, password, loginStatus
 * <p>
 * 业务方法: verifyPassword（验证密码）, updateLoginStatus（更新登录状态）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("n_account")
public class NurseAccount {

    /**
     * 账户主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long accountId;

    /**
     * 关联的护士ID，与 nurses 表关联
     */
    @TableField("nurse_id")
    private Long nurseId;

    /**
     * 登录用户名
     */
    private String username;

    /**
     * 登录密码（实际存储应为加密后的密码）
     */
    private String password;

    /**
     * 登录状态（如：在线、离线、繁忙）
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
     * 护士登录/登出时更新账户状态，用于标识护士当前是否在线可接收任务。
     *
     * @param status 新的登录状态（如：在线、离线、繁忙）
     */
    public void updateLoginStatus(String status) {
        this.loginStatus = status;
    }
}
