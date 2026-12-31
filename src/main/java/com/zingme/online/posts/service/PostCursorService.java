package com.zingme.online.posts.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zingme.online.posts.dto.PostCursor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class PostCursorService {

    private final ObjectMapper objectMapper;

    public String encode(LocalDateTime createdAt, String id) {
        try {
            PostCursor cursor = new PostCursor(createdAt, id);

            byte[] json = objectMapper.writeValueAsBytes(cursor);

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(json);

        } catch (Exception e) {
            throw new IllegalArgumentException("Cannot encode post cursor", e);
        }
    }

    public PostCursor decode(String token) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(token);

            PostCursor cursor = objectMapper.readValue(
                    decoded,
                    PostCursor.class
            );

            if (cursor.createdAt() == null ||
                    cursor.id() == null ||
                    cursor.id().isBlank()) {
                throw new IllegalArgumentException("Invalid cursor");
            }

            return cursor;

        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid post cursor", e);
        }
    }
}
