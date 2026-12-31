package com.zingme.online.messages.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
public class CaptchaService {

    private static final String VERIFY_URL =
            "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private final RestClient.Builder restClientBuilder;

    @Value("${app.turnstile.secret-key}")
    private String captchaSecret;

    public boolean verify(String token) {

        if (token == null || token.isBlank()) {
            return false;
        }

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("secret", captchaSecret);
        body.add("response", token);

        try {
            TurnstileResponse response = restClientBuilder.build()
                    .post()
                    .uri(VERIFY_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(body)
                    .retrieve()
                    .body(TurnstileResponse.class);

            return response != null && Boolean.TRUE.equals(response.success());

        } catch (Exception e) {
            return false;
        }
    }

    private record TurnstileResponse(Boolean success) {
    }
}