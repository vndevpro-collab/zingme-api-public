package com.zingme.online.common;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;

@Service
@RequiredArgsConstructor
public class EncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";

    private static final int KEY_LENGTH = 32;
    private static final int IV_LENGTH = 12;
    private static final int AUTH_TAG_LENGTH = 16;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.encryption.message-key}")
    private String messageEncryptionKey;

    private SecretKeySpec getEncryptionKey() {


        if (messageEncryptionKey == null || messageEncryptionKey.isBlank()) {
            throw new IllegalStateException(
                    "MESSAGE_ENCRYPTION_KEY environment variable is not set"
            );
        }

        try {
            byte[] keyBytes = java.util.HexFormat.of().parseHex(messageEncryptionKey);

            if (keyBytes.length != KEY_LENGTH) {
                throw new IllegalStateException(
                        "Encryption key must be exactly 32 bytes (64 hex characters)"
                );
            }

            return new SecretKeySpec(keyBytes, "AES");

        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "MESSAGE_ENCRYPTION_KEY must be a valid hex string", e
            );
        }
    }

    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }

        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            GCMParameterSpec parameterSpec =
                    new GCMParameterSpec(AUTH_TAG_LENGTH * 8, iv);

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    getEncryptionKey(),
                    parameterSpec
            );

            byte[] encryptedWithTag =
                    cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // Java output: Ciphertext + AuthTag
            int ciphertextLength =
                    encryptedWithTag.length - AUTH_TAG_LENGTH;

            byte[] ciphertext = Arrays.copyOfRange(
                    encryptedWithTag, 0, ciphertextLength
            );

            byte[] authTag = Arrays.copyOfRange(
                    encryptedWithTag, ciphertextLength, encryptedWithTag.length
            );

            // NestJS format: IV + AuthTag + Ciphertext
            byte[] combined = new byte[
                    IV_LENGTH + AUTH_TAG_LENGTH + ciphertext.length
                    ];

            System.arraycopy(iv, 0, combined, 0, IV_LENGTH);

            System.arraycopy(
                    authTag, 0,
                    combined, IV_LENGTH,
                    AUTH_TAG_LENGTH
            );

            System.arraycopy(
                    ciphertext, 0,
                    combined, IV_LENGTH + AUTH_TAG_LENGTH,
                    ciphertext.length
            );

            return Base64.getEncoder().encodeToString(combined);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to encrypt message", e
            );
        }
    }

    private boolean isLikelyEncrypted(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }

        try {
            String trimmed = text.trim();

            byte[] decoded = Base64.getDecoder().decode(trimmed);

            if (decoded.length < IV_LENGTH + AUTH_TAG_LENGTH + 1) {
                return false;
            }

            String reencoded =
                    Base64.getEncoder().encodeToString(decoded);

            return reencoded.replaceAll("=+$", "")
                    .equals(trimmed.replaceAll("=+$", ""));

        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.isEmpty()) {
            return encryptedText;
        }

        if (!isLikelyEncrypted(encryptedText)) {
            return encryptedText;
        }

        try {
            byte[] combined = Base64.getDecoder().decode(
                    encryptedText.trim()
            );

            byte[] iv = Arrays.copyOfRange(
                    combined, 0, IV_LENGTH
            );

            byte[] authTag = Arrays.copyOfRange(
                    combined, IV_LENGTH, IV_LENGTH + AUTH_TAG_LENGTH
            );

            byte[] ciphertext = Arrays.copyOfRange(
                    combined, IV_LENGTH + AUTH_TAG_LENGTH, combined.length
            );

            // Java GCM expects Ciphertext + AuthTag
            byte[] encryptedWithTag = new byte[
                    ciphertext.length + AUTH_TAG_LENGTH
                    ];

            System.arraycopy(
                    ciphertext, 0,
                    encryptedWithTag, 0,
                    ciphertext.length
            );

            System.arraycopy(
                    authTag, 0,
                    encryptedWithTag, ciphertext.length,
                    AUTH_TAG_LENGTH
            );

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            GCMParameterSpec parameterSpec =
                    new GCMParameterSpec(AUTH_TAG_LENGTH * 8, iv);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    getEncryptionKey(),
                    parameterSpec
            );

            byte[] decrypted = cipher.doFinal(encryptedWithTag);

            return new String(decrypted, StandardCharsets.UTF_8);

        } catch (Exception e) {
            // Giữ hành vi tương tự NestJS: decrypt lỗi trả về chuỗi rỗng.
            return "";
        }
    }

    public boolean isEncrypted(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(text);

            return decoded.length >= IV_LENGTH + AUTH_TAG_LENGTH + 1;

        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}