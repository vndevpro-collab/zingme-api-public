package com.zingme.online.users.repository;

import java.time.Instant;

public interface UserProfileInfo {
    String getId();
    String getFullname();
    String getBio();
    String getEmail();
    String getUsername();
    String getAvatar();
    Boolean getIsPro();
    Instant getDate();
    String getPlan();
    Boolean getIsVerifiedBadge();
    Boolean getIsTwoFactorEnabled();

    Object getOtherInfo();
}