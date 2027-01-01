
package com.zingme.online.messages.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class MessageEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";

    private static final int KEY_LENGTH = 32;
    private static final int IV_LENGTH = 12;
    private static final int AUTH_TAG_LENGTH = 16;

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    @Value("${message.encryption-key:}")
    private String encryptionKey;


    private byte[] getEncryptionKey() {
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new IllegalStateException(
                    "MESSAGE_ENCRYPTION_KEY environment variable is not set."
            );
        }

        try {
            byte[] key = HexFormat.of().parseHex(encryptionKey);

            if (key.length != KEY_LENGTH) {
                throw new IllegalStateException(
                        "Encryption key must be exactly 32 bytes (64 hex characters)."
                );
            }

            return key;

        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "MESSAGE_ENCRYPTION_KEY must be a valid hex string."
            );
        }
    }


    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }

        try {
            byte[] key = getEncryptionKey();

            byte[] iv = new byte[IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            SecretKeySpec secretKey =
                    new SecretKeySpec(key, "AES");

            GCMParameterSpec parameterSpec =
                    new GCMParameterSpec(AUTH_TAG_LENGTH * 8, iv);

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    secretKey,
                    parameterSpec
            );

            // Java returns Ciphertext + AuthTag.
            byte[] encryptedWithTag =
                    cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // Separate AuthTag from Ciphertext.
            int ciphertextLength =
                    encryptedWithTag.length - AUTH_TAG_LENGTH;

            byte[] ciphertext = Arrays.copyOfRange(
                    encryptedWithTag,
                    0,
                    ciphertextLength
            );

            byte[] authTag = Arrays.copyOfRange(
                    encryptedWithTag,
                    ciphertextLength,
                    encryptedWithTag.length
            );

            // Combine: IV + AuthTag + Ciphertext.
            byte[] combined = new byte[
                    IV_LENGTH + AUTH_TAG_LENGTH + ciphertext.length
                    ];

            System.arraycopy(iv, 0, combined, 0, IV_LENGTH);

            System.arraycopy(
                    authTag,
                    0,
                    combined,
                    IV_LENGTH,
                    AUTH_TAG_LENGTH
            );

            System.arraycopy(
                    ciphertext,
                    0,
                    combined,
                    IV_LENGTH + AUTH_TAG_LENGTH,
                    ciphertext.length
            );

            return Base64.getEncoder().encodeToString(combined);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to encrypt message.",
                    e
            );
        }
    }


    private boolean isLikelyEncrypted(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }

        try {
            String trimmedText = text.trim();

            byte[] decoded = Base64.getDecoder().decode(trimmedText);

            // IV + AuthTag + at least 1 byte ciphertext.
            if (decoded.length < IV_LENGTH + AUTH_TAG_LENGTH + 1) {
                return false;
            }

            String reencoded =
                    Base64.getEncoder().encodeToString(decoded);

            return trimmedText.replaceAll("=+$", "")
                    .equals(reencoded.replaceAll("=+$", ""));

        } catch (IllegalArgumentException e) {
            return false;
        }
    }


    public String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.isEmpty()) {
            return encryptedText;
        }

        if (!isLikelyEncrypted(encryptedText)) {
            // Backward compatibility with plaintext messages.
            return encryptedText;
        }

        try {
            byte[] key = getEncryptionKey();

            byte[] combined =
                    Base64.getDecoder().decode(encryptedText.trim());

            byte[] iv = Arrays.copyOfRange(
                    combined,
                    0,
                    IV_LENGTH
            );

            byte[] authTag = Arrays.copyOfRange(
                    combined,
                    IV_LENGTH,
                    IV_LENGTH + AUTH_TAG_LENGTH
            );

            byte[] ciphertext = Arrays.copyOfRange(
                    combined,
                    IV_LENGTH + AUTH_TAG_LENGTH,
                    combined.length
            );

            // Java GCM expects Ciphertext + AuthTag.
            byte[] encryptedWithTag = new byte[
                    ciphertext.length + AUTH_TAG_LENGTH
                    ];

            System.arraycopy(
                    ciphertext,
                    0,
                    encryptedWithTag,
                    0,
                    ciphertext.length
            );

            System.arraycopy(
                    authTag,
                    0,
                    encryptedWithTag,
                    ciphertext.length,
                    AUTH_TAG_LENGTH
            );

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            SecretKeySpec secretKey =
                    new SecretKeySpec(key, "AES");

            GCMParameterSpec parameterSpec =
                    new GCMParameterSpec(AUTH_TAG_LENGTH * 8, iv);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey,
                    parameterSpec
            );

            byte[] decrypted = cipher.doFinal(encryptedWithTag);

            return new String(decrypted, StandardCharsets.UTF_8);

        } catch (Exception e) {
            // Preserve old NestJS behavior.
            return "";
        }
    }


    public boolean isEncrypted(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(text);

            return decoded.length >=
                    IV_LENGTH + AUTH_TAG_LENGTH + 1;

        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
