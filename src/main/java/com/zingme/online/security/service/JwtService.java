package com.zingme.online.security.service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.zingme.online.common.EncryptionService;
import com.zingme.online.secretkey.model.SecretKey;
import com.zingme.online.secretkey.repository.SecretKeyRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.List;


@Service
@RequiredArgsConstructor
public class JwtService {

    private final SecretKeyRepository secretKeyRepository;
    private final EncryptionService encryptionService;

    public JWTClaimsSet verifyToken(String encryptedToken) throws Exception {

        // 1. Validate input
        if (encryptedToken == null || encryptedToken.isBlank()) {
            throw new SecurityException("NO_TOKEN");
        }

        // 2. Decrypt token
        String token = encryptionService.decrypt(encryptedToken);

        if (token == null || token.isBlank()) {
            throw new SecurityException("INVALID_TOKEN");
        }

        // 3. Parse JWT
        SignedJWT signedJWT;

        try {
            signedJWT = SignedJWT.parse(token);
        } catch (Exception e) {
            throw new SecurityException("INVALID_TOKEN", e);
        }

        // 4. Check algorithm
        if (!JWSAlgorithm.RS256.equals(
                signedJWT.getHeader().getAlgorithm()
        )) {
            throw new SecurityException("INVALID_JWT_ALGORITHM");
        }

        // 5. Get kid
        String kid = signedJWT.getHeader().getKeyID();

        if (kid == null || kid.isBlank()) {
            throw new SecurityException("MISSING_JWT_KID");
        }

        // 6. Find public key by kid
        SecretKey secretKey = secretKeyRepository.findByIdKey(kid)
                .orElseThrow(() ->
                        new SecurityException("INVALID_KEY_ID")
                );

        String publicKeyPem = secretKey.getPublicKey();

        if (publicKeyPem == null || publicKeyPem.isBlank()) {
            throw new SecurityException("PUBLIC_KEY_NOT_FOUND");
        }

        RSAPublicKey publicKey = parsePublicKey(publicKeyPem);

        // 7. Verify RSA signature
        boolean verified = signedJWT.verify(
                new RSASSAVerifier(publicKey)
        );

        if (!verified) {
            throw new SecurityException("INVALID_JWT_SIGNATURE");
        }

        // 8. Get claims
        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

        // 9. Verify issuer
        if (!"ZingMe".equals(claims.getIssuer())) {
            throw new SecurityException("INVALID_JWT_ISSUER");
        }

        // 10. Verify audience
        List<String> audiences = claims.getAudience();

        if (audiences == null ||
                !audiences.contains("zingme-client")) {
            throw new SecurityException("INVALID_JWT_AUDIENCE");
        }

        // 11. Verify expiration
        Date expiration = claims.getExpirationTime();

        if (expiration == null ||
                !expiration.after(new Date())) {
            throw new SecurityException("TOKEN_EXPIRED");
        }

        // 12. Verify not before
        Date notBefore = claims.getNotBeforeTime();

        if (notBefore != null && notBefore.after(new Date())) {
            throw new SecurityException("TOKEN_NOT_YET_VALID");
        }

        // 13. Verify userId
        Object userId = claims.getClaim("userId");

        if (!(userId instanceof String) ||
                ((String) userId).isBlank()) {
            throw new SecurityException("MISSING_USER_ID");
        }

        // 14. Verify jti
        String jti = claims.getJWTID();

        if (jti == null || jti.isBlank()) {
            throw new SecurityException("MISSING_JTI");
        }

        return claims;
    }

    private RSAPublicKey parsePublicKey(String pem) throws Exception {

        String cleanPem = pem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");

        byte[] decoded = Base64.getDecoder().decode(cleanPem);

        X509EncodedKeySpec keySpec =
                new X509EncodedKeySpec(decoded);

        KeyFactory keyFactory = KeyFactory.getInstance("RSA");

        return (RSAPublicKey) keyFactory.generatePublic(keySpec);
    }
}