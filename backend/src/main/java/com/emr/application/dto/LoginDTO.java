package com.emr.application.dto;

import lombok.Data;

@Data
public class LoginDTO {
    private String username;
    private String password;
    private String role; // doctor / patient / admin
}
