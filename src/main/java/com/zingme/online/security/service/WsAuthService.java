package com.zingme.online.security.service;

import com.nimbusds.jwt.JWTClaimsSet;
import com.zingme.online.security.dto.WsUserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WsAuthService {

    private final JwtService jwtService;

    public WsUserPrincipal authenticate(String cookieHeader) throws Exception {

        if (cookieHeader == null || cookieHeader.isBlank()) {
            throw new SecurityException("NO_COOKIE");
        }

        String encryptedToken = extractCookie(cookieHeader, "token");

        if (encryptedToken == null || encryptedToken.isBlank()) {
            throw new SecurityException("NO_TOKEN");
        }


        JWTClaimsSet claims = jwtService.verifyToken(encryptedToken);

        String userId = (String) claims.getClaim("userId");

        String sessionId = (String) claims.getClaim("sessionId");

        if (sessionId == null || sessionId.isBlank()) {
            throw new SecurityException("MISSING_SESSION_ID");
        }

        return new WsUserPrincipal(userId, sessionId);
    }

    private String extractCookie(String cookieHeader, String name) {

        for (String cookie : cookieHeader.split(";")) {

            String[] parts = cookie.trim().split("=", 2);

            if (parts.length == 2 && parts[0].equals(name)) {
                return parts[1];
            }
        }

        return null;
    }
}