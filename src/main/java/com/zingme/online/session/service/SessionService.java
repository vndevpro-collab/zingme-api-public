package com.zingme.online.session.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zingme.online.session.dto.SessionData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SessionService {

    private static final String SESSION_PREFIX = "user-zingme:login";
    private static final String REFRESH_PREFIX = "refresh-zingme";
    private static final String SESSION_LOOKUP_PREFIX = "session_zingme:";

    private static final long TTL = 7 * 24 * 60 * 60;

    private final StringRedisTemplate redisTemplate;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    // DTO đầu vào khi tạo session
    public record CreateSessionParams(
            String userId,
            String sessionId,
            String ip,
            String ua,
            String refreshToken,
            String deviceId,
            String country,
            String autonomousSystemOrganization,
            String aesKey
    ) {
    }

    // 1. Tạo session
    public void createSession(CreateSessionParams params) {

        String userId = params.userId();
        String sessionId = params.sessionId();

        String sessionKey =
                SESSION_PREFIX + ":" + userId + ":" + sessionId;

        String refreshKey =
                REFRESH_PREFIX + ":" + userId + ":" + sessionId;

        String lookupKey = SESSION_LOOKUP_PREFIX + sessionId;

        String refreshHash = passwordEncoder.encode(
                params.refreshToken()
        );

        long now = System.currentTimeMillis();

        SessionData sessionData = new SessionData(
                userId,
                params.ip(),
                params.ua(),
                params.deviceId(),
                params.country(),
                params.autonomousSystemOrganization(),
                params.aesKey(),
                now
        );

        try {
            String sessionJson = objectMapper.writeValueAsString(
                    new SessionData(
                            null,
                            params.ip(),
                            params.ua(),
                            params.deviceId(),
                            params.country(),
                            params.autonomousSystemOrganization(),
                            params.aesKey(),
                            now
                    )
            );

            String lookupJson =
                    objectMapper.writeValueAsString(sessionData);

            Duration duration = Duration.ofSeconds(TTL);

            redisTemplate.opsForValue().set(
                    sessionKey, sessionJson, duration
            );

            redisTemplate.opsForValue().set(
                    lookupKey, lookupJson, duration
            );

            redisTemplate.opsForValue().set(
                    refreshKey, refreshHash, duration
            );

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Cannot serialize session data", e
            );
        }
    }

    // 2. Thu hồi các thiết bị khác
    public void revokeOtherDevices(
            String userId,
            String currentDeviceId
    ) {
        List<String> sessionKeys = scanKeys(
                SESSION_PREFIX + ":" + userId + ":*"
        );

        List<String> revokeKeys = new ArrayList<>();

        for (String key : sessionKeys) {

            String sessionJson =
                    redisTemplate.opsForValue().get(key);

            if (sessionJson == null) {
                continue;
            }

            SessionData session = parseSession(sessionJson);

            if (session == null) {
                continue;
            }

            if (!java.util.Objects.equals(
                    session.deviceId(), currentDeviceId
            )) {
                String sessionId = extractSessionId(key);

                revokeKeys.add(key);
                revokeKeys.add(
                        REFRESH_PREFIX + ":" + userId + ":" + sessionId
                );
                revokeKeys.add(SESSION_LOOKUP_PREFIX + sessionId);
            }
        }

        deleteKeys(revokeKeys);
    }

    // 3. Thu hồi các session khác
    public void revokeOtherSessions(
            String userId,
            String currentSessionId
    ) {
        List<String> sessionKeys = scanKeys(
                SESSION_PREFIX + ":" + userId + ":*"
        );

        List<String> revokeKeys = new ArrayList<>();

        for (String key : sessionKeys) {

            String sessionId = extractSessionId(key);

            if (!sessionId.equals(currentSessionId)) {
                revokeKeys.add(key);
                revokeKeys.add(
                        REFRESH_PREFIX + ":" + userId + ":" + sessionId
                );
            }
        }

        deleteKeys(revokeKeys);
    }

    // 4. Rotate refresh token
    public void rotateRefreshToken(
            String userId,
            String sessionId,
            String newRefreshToken
    ) {
        String refreshKey =
                REFRESH_PREFIX + ":" + userId + ":" + sessionId;

        String refreshHash = passwordEncoder.encode(newRefreshToken);

        redisTemplate.opsForValue().set(
                refreshKey,
                refreshHash,
                Duration.ofSeconds(TTL)
        );
    }

    // 5. Kiểm tra session
    public String validateSession(
            String userId,
            String sessionId
    ) {
        String key =
                SESSION_PREFIX + ":" + userId + ":" + sessionId;

        return redisTemplate.opsForValue().get(key);
    }

    // 6. Lấy session theo sessionId
    public SessionData getSessionBySessionId(String sessionId) {

        String sessionJson = redisTemplate.opsForValue().get(
                SESSION_LOOKUP_PREFIX + sessionId
        );

        if (sessionJson == null) {
            return null;
        }

        return parseSession(sessionJson);
    }

    // 7. Lấy refresh token hash
    public String getRefreshHash(
            String userId,
            String sessionId
    ) {
        String key =
                REFRESH_PREFIX + ":" + userId + ":" + sessionId;

        return redisTemplate.opsForValue().get(key);
    }

    public void revokeSession(
            String userId,
            String sessionId
    ) {
        redisTemplate.delete(List.of(
                SESSION_PREFIX + ":" + userId + ":" + sessionId,
                REFRESH_PREFIX + ":" + userId + ":" + sessionId,
                SESSION_LOOKUP_PREFIX + sessionId
        ));
    }

    // 9. SCAN Redis keys
    public List<String> scanKeys(String pattern) {

        return redisTemplate.execute(
                (RedisCallback<List<String>>) connection -> {

                    List<String> keys = new ArrayList<>();

                    ScanOptions options = ScanOptions.scanOptions()
                            .match(pattern)
                            .count(100)
                            .build();

                    try (Cursor<byte[]> cursor =
                                 connection.scan(options)) {

                        while (cursor.hasNext()) {
                            keys.add(new String(
                                    cursor.next(),
                                    StandardCharsets.UTF_8
                            ));
                        }
                    }

                    return keys;
                }
        );
    }

    public void revokeAllUserSessions(String userId) {

        List<String> sessionKeys = scanKeys(
                SESSION_PREFIX + ":" + userId + ":*"
        );

        if (sessionKeys.isEmpty()) {
            return;
        }

        List<String> refreshKeys = sessionKeys.stream()
                .map(key -> {
                    String sessionId = extractSessionId(key);

                    return REFRESH_PREFIX + ":" + userId + ":" + sessionId;
                })
                .toList();

        List<String> allKeys = new ArrayList<>(sessionKeys);
        allKeys.addAll(refreshKeys);

        deleteKeys(allKeys);
    }

    // 11. Gia hạn session
    public void extendSession(
            String userId,
            String sessionId
    ) {
        String key =
                SESSION_PREFIX + ":" + userId + ":" + sessionId;

        String data = redisTemplate.opsForValue().get(key);

        if (data != null) {
            redisTemplate.opsForValue().set(
                    key,
                    data,
                    Duration.ofSeconds(TTL)
            );
        }
    }

    // Helpers
    private SessionData parseSession(String json) {
        try {
            return objectMapper.readValue(json, SessionData.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Invalid session JSON", e
            );
        }
    }

    private String extractSessionId(String key) {
        int lastColon = key.lastIndexOf(':');
        return key.substring(lastColon + 1);
    }

    private void deleteKeys(List<String> keys) {
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}