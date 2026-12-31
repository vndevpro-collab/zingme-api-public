package com.zingme.online.secretkey.service;

import com.zingme.online.secretkey.model.SecretKey;
import com.zingme.online.secretkey.repository.SecretKeyRepository;
import com.zingme.online.common.EncryptionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class JwtKeyService {

    private final SecretKeyRepository secretKeyRepository;
    private final StringRedisTemplate redisTemplate;
    private final EncryptionService encryptionService;

    private SecretKey activeKey;

    @jakarta.annotation.PostConstruct
    public void initialize() {

        SecretKey key = secretKeyRepository
                .findFirstByIsActiveTrueOrderByCreatedAtDesc()
                .orElse(null);

        if (key == null) {
            createInitialKey();
            key = secretKeyRepository
                    .findFirstByIsActiveTrueOrderByCreatedAtDesc()
                    .orElseThrow(() ->
                            new IllegalStateException("No active RSA key")
                    );
        }

        this.activeKey = decryptPrivateKey(key);
    }

    // Generate RSA 2048
    private KeyPair generateKeyPair() throws Exception {

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        return generator.generateKeyPair();
    }

    private String generateKeyId() {

        String timestamp = DateTimeFormatter
                .ofPattern("yyyyMMddHHmm")
                .withZone(ZoneOffset.UTC)
                .format(Instant.now());

        return "k_" + timestamp;
    }

    private void createInitialKey() {

        try {

            KeyPair keyPair = generateKeyPair();

            String publicKey = toPem(
                    "PUBLIC KEY",
                    keyPair.getPublic().getEncoded()
            );

            String privateKey = toPem(
                    "PRIVATE KEY",
                    keyPair.getPrivate().getEncoded()
            );

            String encryptedPrivateKey =
                    encryptionService.encrypt(privateKey);

            SecretKey key = new SecretKey();

            key.setIdKey(generateKeyId());
            key.setPublicKey(publicKey);
            key.setPrivateKey(encryptedPrivateKey);
            key.setActive(true);

            secretKeyRepository.save(key);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Cannot create initial RSA key", e
            );
        }
    }

    public SecretKey getActiveKey() {

        if (activeKey == null) {
            throw new IllegalStateException("No active RSA key");
        }

        return activeKey;
    }

    public SecretKey getKeyById(String kid) {

        return secretKeyRepository.findByIdKey(kid)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid key id")
                );
    }

    private SecretKey decryptPrivateKey(SecretKey key) {

        key.setPrivateKey(
                encryptionService.decrypt(key.getPrivateKey())
        );

        return key;
    }

    private String toPem(String type, byte[] encoded) {

        String base64 = Base64.getMimeEncoder(
                64,
                "\n".getBytes()
        ).encodeToString(encoded);

        return "-----BEGIN " + type + "-----\n"
                + base64
                + "\n-----END " + type + "-----";
    }

    // Rotation mỗi ngày lúc 03:00
    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Ho_Chi_Minh")
    public void handleNightlyRotation() {

        String lockKey = "lock-key-manager-rs256";
        String lockValue = UUID.randomUUID().toString();

        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(
                        lockKey,
                        lockValue,
                        30,
                        TimeUnit.SECONDS
                );

        if (!Boolean.TRUE.equals(acquired)) {
            return;
        }

        try {
            executeRotationWithRetry();
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    private void executeRotationWithRetry() {

        for (int i = 0; i < 3; i++) {

            try {
                performKeyRotation();
                return;

            } catch (Exception e) {

                if (i == 2) {
                    throw new IllegalStateException(
                            "RSA key rotation failed", e
                    );
                }

                try {
                    Thread.sleep(50L + i * 50L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(interrupted);
                }
            }
        }
    }

    @Transactional
    public void performKeyRotation() {

        try {

            KeyPair keyPair = generateKeyPair();

            String publicKey = toPem(
                    "PUBLIC KEY",
                    keyPair.getPublic().getEncoded()
            );

            String privateKey = toPem(
                    "PRIVATE KEY",
                    keyPair.getPrivate().getEncoded()
            );

            String encryptedPrivateKey =
                    encryptionService.encrypt(privateKey);

            secretKeyRepository.deactivateAllActiveKeys();

            SecretKey newKey = new SecretKey();

            newKey.setIdKey(generateKeyId());
            newKey.setPublicKey(publicKey);
            newKey.setPrivateKey(encryptedPrivateKey);
            newKey.setActive(true);

            secretKeyRepository.save(newKey);

            // Cập nhật active key sau khi tạo thành công
            newKey.setPrivateKey(privateKey);
            this.activeKey = newKey;

            log.info("RSA key rotated successfully: {}", newKey.getIdKey());

        } catch (Exception e) {
            throw new IllegalStateException("RSA rotation failed", e);
        }
    }

    private void releaseLock(String lockKey, String lockValue) {

        String script = """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            else
                return 0
            end
            """;

        redisTemplate.execute(
                new org.springframework.data.redis.core.script
                        .DefaultRedisScript<>(script, Long.class),
                java.util.List.of(lockKey),
                lockValue
        );
    }

    // Xóa key cũ sau 180 ngày
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void handleOldKeysCleanup() {

        Instant retentionDate =
                Instant.now().minusSeconds(180L * 24 * 60 * 60);

        int deleted = secretKeyRepository.deleteOldInactiveKeys(
                retentionDate
        );

        if (deleted > 0) {
            log.info("Deleted {} old RSA keys", deleted);
        }
    }
}