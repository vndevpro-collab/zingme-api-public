
package com.zingme.online.messages.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

@Service
public class MessageRateLimitService {

    private final StringRedisTemplate redis;
    public MessageRateLimitService(StringRedisTemplate redis) {
        this.redis = redis;
    }


    public void check(String senderId) {
        String key = "msg_rate:" + senderId;

        Long count = redis.opsForValue().increment(key);

        if (count != null && count == 1) {
            redis.expire(key, Duration.ofSeconds(3));
        }

        if (count != null && count > 5) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn đang gửi tin quá nhanh! Vui lòng chờ 3 giây."
            );
        }
    }


    public boolean checkImageSpam(String senderId) {
        String key = "rate_limit:image:" + senderId;

        int limit = 5;
        int windowSeconds = 60;

        Long currentCount = redis.opsForValue().increment(key);

        if (currentCount != null && currentCount == 1) {
            redis.expire(key, Duration.ofSeconds(windowSeconds));
        }

        return currentCount != null && currentCount > limit;
    }


    public boolean checkConversationSpam(
            String senderId,
            String receiverId
    ) {
        String key = "msg_rate:" + senderId + ":" + receiverId;

        Long count = redis.opsForValue().increment(key);

        if (count != null && count == 1) {
            redis.expire(key, Duration.ofSeconds(30));
        }

        return count != null && count > 10;
    }


    public void checkPair(String senderId, String receiverId) {
        String key = "msg_pair:" + senderId + ":" + receiverId;

        Long count = redis.opsForValue().increment(key);

        if (count != null && count == 1) {
            redis.expire(key, Duration.ofSeconds(3));
        }

        if (count != null && count > 3) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn đang nhắn dồn dập người này quá nhanh."
            );
        }
    }


    public boolean checkDuplicate(String senderId, String content) {
        String key = "msg_last3:" + senderId;
        String msg = content.trim();

        redis.opsForList().leftPush(key, msg);

        redis.opsForList().trim(key, 0, 2);

        redis.expire(key, Duration.ofHours(1));

        List<String> last3 = redis.opsForList().range(key, 0, 2);

        if (last3 == null || last3.size() != 3) {
            return false;
        }

        return last3.stream().allMatch(m -> m.equals(msg));
    }
}
