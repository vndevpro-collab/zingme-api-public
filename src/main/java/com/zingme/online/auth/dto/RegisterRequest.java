package com.zingme.online.auth.dto;

import com.fasterxml.jackson.annotation.JsonSetter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Setter;

public class RegisterRequest {

    @Setter
    @NotBlank(message = "Fullname không được để trống")
    @Size(max = 255)
    private String fullname;

    @NotBlank(message = "Username không được để trống")
    @Size(min = 3, max = 20)
    @Pattern(
            regexp = "^[a-z0-9]{3,20}$",
            message = "Tên tài khoản phải từ 3-20 ký tự, chỉ chứa chữ cái thường và số."
    )
    private String username;

    @NotBlank(message = "Password không được để trống")
    @Size(min = 8, max = 100)
    private String password;


    public String getFullname() {
        return fullname;
    }

    public String getUsername() {
        return username;
    }

    @JsonSetter("username")
    public void setUsername(String username) {
        if (username == null) {
            this.username = null;
            return;
        }

        this.username = username
                .replaceAll("[\\u200B-\\u200D\\uFEFF\\u2060\\u3164\\uFFA0\\uFFF0-\\uFFFF]", "")
                .trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}