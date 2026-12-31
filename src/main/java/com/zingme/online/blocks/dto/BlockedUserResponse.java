package com.zingme.online.blocks.dto;

import java.time.LocalDateTime;

public record BlockedUserResponse(
        String id,
        LocalDateTime createdAt,
        String userId,
        String fullname,
        String username,
        String avatar
) {}