package com.zingme.online.users.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank(message = "Fullname không được để trống")
    @Size(max = 255)
    private String fullname;

    @NotBlank(message = "Username không được để trống")
    @Size(min = 3, max = 50)
    private String username;

    @NotBlank(message = "Password không được để trống")
    @Size(min = 8, max = 100)
    private String password;
}