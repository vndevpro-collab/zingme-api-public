package com.zingme.online.security.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserPrincipal {

    private String id;
    private String role;
    private String email;
    private String sessionId;
    private String deviceId;
}