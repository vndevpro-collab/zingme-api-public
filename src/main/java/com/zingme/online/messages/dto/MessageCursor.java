package com.zingme.online.messages.dto;

import java.time.LocalDateTime;

public record MessageCursor(
        LocalDateTime createdAt,
        String id
) {}
