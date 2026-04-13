package com.example.demo.service;

public interface CaptchaService {
    void saveCode(String uuid, String code);

    boolean verifyAndConsume(String uuid, String inputCode);
}

