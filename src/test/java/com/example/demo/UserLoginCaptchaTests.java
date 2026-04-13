package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import javax.servlet.http.Cookie;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserLoginCaptchaTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Test
    void loginShouldFailWhenCaptchaIsInvalid() throws Exception {
        String body = "{\"loginName\":\"admin\",\"password\":\"123456\",\"code\":\"ABCD\",\"uuid\":\"not-exists\"}";

        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("验证码错误或已过期"));
    }

    @Test
    void loginShouldFailWhenUuidIsMissing() throws Exception {
        String body = "{\"loginName\":\"admin\",\"password\":\"123456\",\"code\":\"ABCD\",\"uuid\":\"\"}";

        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("验证码标识缺失，请先获取验证码"));
    }

    @Test
    void loginShouldFailWhenRequestBodyIsEmpty() throws Exception {
        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("验证码错误或已过期"));
    }

    @Test
    void loginShouldUseCookieUuidWhenRequestUuidIsMissing() throws Exception {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set("captcha:login:" + uuid, "3B9T", 120, TimeUnit.SECONDS);

        String body = "{\"loginName\":\"admin\",\"password\":\"123456\",\"code\":\"3b9t\"}";
        mockMvc.perform(post("/user/login")
                        .cookie(new Cookie("captcha_uuid", uuid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                // 验证码通过后会继续进入账号密码校验分支，因此不应返回验证码相关错误。
                .andExpect(content().string(not(containsString("验证码错误或已过期"))))
                .andExpect(content().string(not(containsString("验证码标识缺失"))));
    }
}


