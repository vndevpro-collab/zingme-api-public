package com.zingme.online.session.dto;

import java.sql.Time;

public record SessionData(
        String userId,
        String ip,
        String ua,
        String deviceId,
        String country,
        String netWork,
        String aesKey,
        Long createdAt
) {

}