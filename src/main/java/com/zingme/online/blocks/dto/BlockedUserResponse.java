package com.zingme.online.blocks.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
public class BlockedUserResponse {
    String id;
    LocalDateTime createdAt;
    String userId;
    String fullname;
    String username;
    String avatar;
}