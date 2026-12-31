package com.zingme.online.friends.controller;

import com.zingme.online.friends.service.FriendsService;
import com.zingme.online.security.dto.UserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.zingme.online.friends.repository.FriendInfo;

@RestController
@RequestMapping("/friends")
@RequiredArgsConstructor
public class FriendController {

    private final FriendsService friendsService;

    @GetMapping
    public Page<FriendInfo> getFriends(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String search
    ) {
        return friendsService.getFriends(
                principal.getId(),
                page,
                limit,
                search
        );
    }
}