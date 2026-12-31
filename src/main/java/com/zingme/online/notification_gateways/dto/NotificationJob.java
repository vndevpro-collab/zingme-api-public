package com.zingme.online.notification_gateways.dto;

import java.util.Map;

public record NotificationJob(
        String type,
        Map<String, Object> payload
) {}