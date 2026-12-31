package com.zingme.online.posts.controller;

import com.zingme.online.posts.dto.PostsResponse;
import com.zingme.online.posts.service.PostsService;
import com.zingme.online.security.dto.UserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
public class PostsController {

    private final PostsService postsService;

    @GetMapping
    public ResponseEntity<PostsResponse> getAllPosts(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String pageToken,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tagName,
            @RequestParam(required = false) String categoryName
    ) {
        String userId = principal != null
                ? principal.getId()
                : null;

        return ResponseEntity.ok(
                postsService.getAllPosts(
                        pageToken,
                        limit,
                        userId,
                        keyword,
                        tagName,
                        categoryName
                )
        );
    }
}