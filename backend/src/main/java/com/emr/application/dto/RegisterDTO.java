package com.emr.application.dto;

import lombok.Data;

/**
 * 注册请求数据传输对象（DTO）。
 *
 * 前端在用户注册时，将注册表单数据（姓名、身份证号、性别、年龄、
 * 联系方式、密码、确认密码、科室ID、角色）封装为 JSON 对象
 * 发送到后端，Spring MVC 反序列化为 RegisterDTO 实例，
 * 供 Controller 传递给 Service 层完成用户注册逻辑。
 *
 * 注意：该 DTO 同时服务于医生注册和患者注册两种场景，
 * 通过 role 字段区分注册类型。医生注册时需要提供 departmentId（所属科室），
 * 患者注册时 departmentId 可为 null。
 *
 * 使用 Lombok @Data 注解自动生成 getter、setter、toString、equals 和 hashCode 方法。
 */
@Data
public class RegisterDTO {

    /** 用户真实姓名 */
    private String name;

    /** 身份证号码，用于身份唯一性校验 */
    private String idCard;

    /** 性别：男 / 女 */
    private String gender;

    /** 年龄 */
    private Integer age;

    /** 联系方式（手机号码） */
    private String contact;

    /** 登录密码（明文传输，后端加密后存储） */
    private String password;

    /** 确认密码，用于前端校验两次输入是否一致，后端也需要验证 */
    private String confirmPassword;

    /** 所属科室 ID：仅医生注册时需要填写，患者注册时可为 null */
    private Long departmentId;

    /** 角色标识：doctor（医生）/ patient（患者） */
    private String role; // doctor / patient
}
