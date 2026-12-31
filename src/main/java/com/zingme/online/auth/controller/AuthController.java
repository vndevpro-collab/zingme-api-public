package com.zingme.online.auth.controller;

import com.zingme.online.auth.service.AuthService;
import com.zingme.online.auth.dto.RegisterRequest;
import com.zingme.online.auth.dto.RegisterResponse;
import com.zingme.online.auth.service.TurnstileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TurnstileService turnstileService;

    public AuthController(AuthService authService, TurnstileService turnstileService) {
        this.authService = authService;
        this.turnstileService = turnstileService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request,

            @RequestHeader(value = "Authorization", required = false)
            String authorization,

            @RequestHeader(value = "cloudflarecaptcha", required = false)
            String captchaToken,

            HttpServletRequest httpRequest
    ) {

        String ip = httpRequest.getRemoteAddr();

        turnstileService.verify(captchaToken, ip);

        RegisterResponse response = authService.register(
                request,
                authorization
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}