package com.zingme.online.groups.dto;

import com.zingme.online.groups.model.GroupStatus;

import java.time.LocalDateTime;

public record CreateGroupResponse(
        String id,
        String name,
        String description,
        GroupStatus status,
        String adminId,
        LocalDateTime createdAt
) {}