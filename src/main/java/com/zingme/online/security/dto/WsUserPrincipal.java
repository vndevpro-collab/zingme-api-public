package com.zingme.online.security.dto;

public record WsUserPrincipal(
        String userId,
        String sessionId
) {}