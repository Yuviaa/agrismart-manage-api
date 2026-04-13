package com.example.demo.service.impl;

import com.example.demo.service.CaptchaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Service
public class RedisCaptchaService implements CaptchaService {
    private static final String VERIFY_AND_CONSUME_SCRIPT =
            "local v = redis.call('GET', KEYS[1]); " +
            "if (not v) then return 0 end; " +
            "redis.call('DEL', KEYS[1]); " +
            "if string.lower(v) == string.lower(ARGV[1]) then return 1 else return 0 end;";

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> verifyScript;

    @Value("${captcha.expire-seconds:120}")
    private long expireSeconds;

    @Value("${captcha.key-prefix:captcha:login:}")
    private String keyPrefix;

    public RedisCaptchaService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.verifyScript = new DefaultRedisScript<>();
        this.verifyScript.setScriptText(VERIFY_AND_CONSUME_SCRIPT);
        this.verifyScript.setResultType(Long.class);
    }

    @Override
    public void saveCode(String uuid, String code) {
        if (isBlank(uuid) || isBlank(code) || expireSeconds <= 0) {
            return;
        }
        redisTemplate.opsForValue().set(buildKey(uuid), code.toUpperCase(Locale.ROOT), expireSeconds, TimeUnit.SECONDS);
    }

    @Override
    public boolean verifyAndConsume(String uuid, String inputCode) {
        if (isBlank(uuid) || isBlank(inputCode)) {
            return false;
        }
        Long result = redisTemplate.execute(verifyScript, Collections.singletonList(buildKey(uuid)), inputCode);
        return result != null && result == 1L;
    }

    private String buildKey(String uuid) {
        return keyPrefix + uuid;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

