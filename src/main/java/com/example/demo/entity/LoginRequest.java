package com.example.demo.entity;

import lombok.Data;

@Data
public class LoginRequest {
    private String loginName;
    private String password;
    private String code;
    private String uuid;
}

