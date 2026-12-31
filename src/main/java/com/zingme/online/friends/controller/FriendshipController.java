package com.zingme.online.friends.controller;

import com.zingme.online.friends.dto.FriendshipStatus;
import com.zingme.online.friends.service.FriendShipService;
import com.zingme.online.security.dto.UserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


import java.util.Map;

@RestController
@RequestMapping("/friends")
@RequiredArgsConstructor
public class FriendshipController {

    private final FriendShipService friendShipService;

    @GetMapping("/{targetUserId}/status")
    public ResponseEntity<FriendshipStatus> getFriendshipStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String targetUserId
    ) {
        return ResponseEntity.ok(
                friendShipService.getFriendshipStatus(
                        principal.getId(),
                        targetUserId
                )
        );
    }

    @DeleteMapping("/{friendId}")
    public ResponseEntity<?> unfriend(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String friendId
    ) {
        friendShipService.unfriend(
                principal.getId(),
                friendId
        );

        return ResponseEntity.ok(
                Map.of("message", "Đã hủy kết bạn")
        );
    }
}