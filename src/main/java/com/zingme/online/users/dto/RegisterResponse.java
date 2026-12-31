package com.zingme.online.users.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RegisterResponse {

    private String id;
    private String username;
    private String email;
    private String fullname;
}