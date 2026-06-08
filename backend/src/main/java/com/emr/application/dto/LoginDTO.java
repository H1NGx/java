package com.emr.application.dto;

import lombok.Data;

/**
 * 登录请求数据传输对象（DTO）。
 *
 * 前端在用户登录时，将表单数据（用户名、密码、角色）封装为 JSON 对象
 * 发送到后端，Spring MVC 会将该 JSON 反序列化为 LoginDTO 实例，
 * 供 Controller 层传递给 Service 层进行身份验证。
 *
 * 使用 Lombok @Data 注解自动生成 getter、setter、toString、equals 和 hashCode 方法。
 */
@Data
public class LoginDTO {

    /** 用户名（登录账号） */
    private String username;

    /** 登录密码（明文传输，后端进行加密比对） */
    private String password;

    /** 角色标识：doctor（医生）/ patient（患者）/ admin（管理员） */
    private String role; // doctor / patient / admin
}
