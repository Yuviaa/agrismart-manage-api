package com.example.demo.controller;

import com.example.demo.entity.Result;
import com.example.demo.service.CaptchaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletResponse;

@RestController
public class CaptchaController {
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LEN = 4;
    private static final int WIDTH = 130;
    private static final int HEIGHT = 48;
    private final CaptchaService captchaService;

    @Value("${captcha.expire-seconds:120}")
    private long expireSeconds;

    public CaptchaController(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @GetMapping("/captchaImage")
    public Result<Map<String, String>> getCode(HttpServletResponse response) {
        String code = randomCode();
        String uuid = UUID.randomUUID().toString().replace("-", "");
        captchaService.saveCode(uuid, code);

        // 将验证码唯一标识写入 Cookie，兼容前端未显式传 uuid 的场景。
        Cookie captchaCookie = new Cookie("captcha_uuid", uuid);
        captchaCookie.setPath("/");
        captchaCookie.setHttpOnly(true);
        captchaCookie.setMaxAge((int) expireSeconds);
        response.addCookie(captchaCookie);

        String base64Image = generateBase64Image(code);
        Map<String, String> data = new HashMap<>();
        data.put("uuid", uuid);
        data.put("img", base64Image);
        data.put("expireSeconds", String.valueOf(expireSeconds));

        return Result.success(data);
    }

    private String randomCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder(CODE_LEN);
        for (int i = 0; i < CODE_LEN; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    private String generateBase64Image(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(new Color(245, 248, 250));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            g.setFont(new Font("Arial", Font.BOLD, 30));

            Random random = new Random();
            for (int i = 0; i < 8; i++) {
                g.setColor(new Color(random.nextInt(180), random.nextInt(180), random.nextInt(180)));
                int x1 = random.nextInt(WIDTH);
                int y1 = random.nextInt(HEIGHT);
                int x2 = random.nextInt(WIDTH);
                int y2 = random.nextInt(HEIGHT);
                g.drawLine(x1, y1, x2, y2);
            }

            for (int i = 0; i < code.length(); i++) {
                g.setColor(new Color(20 + random.nextInt(120), 20 + random.nextInt(120), 20 + random.nextInt(120)));
                g.drawString(String.valueOf(code.charAt(i)), 18 + i * 26, 34 + random.nextInt(6));
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "png", output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception e) {
            throw new RuntimeException("验证码生成失败", e);
        } finally {
            g.dispose();
        }
    }
}



