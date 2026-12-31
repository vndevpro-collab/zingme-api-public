
package com.zingme.online.messages.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class ClientEncryptionService {

    private static final String ALGORITHM = "AES/GCM/NoPadding";

    private static final int KEY_LENGTH = 32;
    private static final int IV_LENGTH = 12;
    private static final int AUTH_TAG_LENGTH = 16;

    public String decryptClientPayload(
            String encryptedContent,
            String ivBase64,
            String keyHex
    ) {
        try {
            byte[] key = HexFormat.of().parseHex(keyHex);

            if (key.length != KEY_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid AES-256 key"
                );
            }

            byte[] encryptedBuffer =
                    Base64.getDecoder().decode(encryptedContent);

            byte[] iv = Base64.getDecoder().decode(ivBase64);

            if (iv.length != IV_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid IV length: " + iv.length
                );
            }

            if (encryptedBuffer.length < AUTH_TAG_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid encrypted content"
                );
            }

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

            // Node.js encryptedBuffer = ciphertext + authTag.
            // Java GCM cũng nhận ciphertext + authTag trong doFinal().
            byte[] decrypted = cipher.doFinal(encryptedBuffer);

            return new String(
                    decrypted,
                    java.nio.charset.StandardCharsets.UTF_8
            );

        } catch (ResponseStatusException e) {
            throw e;

        } catch (AEADBadTagException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to decrypt client payload: authentication failed"
            );

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to decrypt client payload"
            );
        }
    }
}
