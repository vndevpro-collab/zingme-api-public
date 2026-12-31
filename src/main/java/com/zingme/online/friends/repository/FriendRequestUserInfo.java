package com.zingme.online.friends.repository;

import java.time.Instant;

public interface FriendRequestUserInfo {
    String getRequestId();
    Instant getCreatedAt();

    String getUserId();
    String getUsername();
    String getFullname();
    String getAvatar();
    Boolean getOnline();
    Boolean getIsVerifiedBadge();
}