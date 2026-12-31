package com.zingme.online.posts.dto;

import java.time.LocalDateTime;

public record PostCursor(
        LocalDateTime createdAt,
        String id
) {}