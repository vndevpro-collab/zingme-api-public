package com.zingme.online.friends.repository;

import java.time.Instant;

public interface FriendInfo {
    String getId();
    String getUsername();
    String getFullname();
    String getAvatar();
    Boolean getOnline();
    Instant getLastSeen();
    Boolean getIsVerifiedBadge();
}