package com.zingme.online.messages.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class MessageAntiSpamService {

    private final StringRedisTemplate redisTemplate;

    private static final String CAPTCHA_PREFIX = "need_captcha:";
    private static final Duration CAPTCHA_TTL = Duration.ofSeconds(600);

    // Đánh dấu user cần CAPTCHA trong 10 phút
    public void markRequireCaptcha(String userId) {
        redisTemplate.opsForValue().set(
                CAPTCHA_PREFIX + userId,
                "1",
                CAPTCHA_TTL
        );
    }

    // Kiểm tra user có cần CAPTCHA không
    public boolean requireCaptcha(String userId) {
        String value = redisTemplate.opsForValue().get(
                CAPTCHA_PREFIX + userId
        );

        return value != null;
    }

    // Xóa trạng thái yêu cầu CAPTCHA
    public void clearCaptcha(String userId) {
        redisTemplate.delete(CAPTCHA_PREFIX + userId);
    }
}