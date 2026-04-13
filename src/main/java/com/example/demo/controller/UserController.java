package com.example.demo.controller;

import com.example.demo.entity.LoginRequest;
import com.example.demo.entity.Result;
import com.example.demo.entity.User;
import com.example.demo.service.CaptchaService;
import com.example.demo.service.UserService;
import com.example.demo.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private CaptchaService captchaService;

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    public Result<String> login(@RequestBody(required = false) LoginRequest request, HttpServletRequest servletRequest) {
        if (request == null || isBlank(request.getCode())) {
            return Result.error("验证码错误或已过期");
        }

        // 优先使用请求体 uuid，缺失时回退到 captcha_uuid Cookie，兼容旧前端参数。
        String captchaUuid = isBlank(request.getUuid()) ? getCaptchaUuidFromCookie(servletRequest) : request.getUuid();
        if (isBlank(captchaUuid)) {
            return Result.error("验证码标识缺失，请先获取验证码");
        }

        if (!captchaService.verifyAndConsume(captchaUuid, request.getCode())) {
            return Result.error("验证码错误或已过期");
        }

        User dbUser = userService.getByUsername(request.getLoginName());
        if (dbUser != null) {
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            if (encoder.matches(request.getPassword(), dbUser.getPassword())) {
                String token = JwtUtil.generateToken(dbUser.getLoginName());
                return Result.success(token);
            }
        }
        return Result.error("用户名或密码错误");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String getCaptchaUuidFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null || cookies.length == 0) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if ("captcha_uuid".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    @GetMapping("/info")
    public Result<User> info(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        if (JwtUtil.validateToken(token)) {
            String loginName = JwtUtil.getClaims(token).getSubject();
            User user = userService.getByUsername(loginName);
            return Result.success(user);
        }
        return Result.error("无效Token");
    }
}
