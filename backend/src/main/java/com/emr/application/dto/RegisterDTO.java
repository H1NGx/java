package com.emr.application.dto;

import lombok.Data;

@Data
public class RegisterDTO {
    private String name;
    private String idCard;
    private String gender;
    private Integer age;
    private String contact;
    private String password;
    private String confirmPassword;
    private Long departmentId;
    private String role; // doctor / patient
}
