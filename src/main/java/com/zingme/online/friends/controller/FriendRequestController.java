package com.zingme.online.friends.controller;

import com.zingme.online.friends.model.FriendRequest;
import com.zingme.online.friends.service.FriendRequestService;
import com.zingme.online.security.dto.UserPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/friends/requests")
@RequiredArgsConstructor
public class FriendRequestController {

    private final FriendRequestService friendRequestService;

    @PostMapping("/{receiverId}")
    public ResponseEntity<?> sendFriendRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String receiverId
    ) {
        FriendRequest request = friendRequestService.sendFriendRequest(
                principal.getId(),
                receiverId
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "message", "Đã gửi lời mời kết bạn",
                        "data", request.getId()
                )
        );
    }

    @DeleteMapping("/{receiverId}")
    public ResponseEntity<?> cancelFriendRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String receiverId
    ) {
        friendRequestService.cancelFriendRequest(
                principal.getId(),
                receiverId
        );

        return ResponseEntity.ok(
                Map.of("message", "Đã hủy lời mời kết bạn")
        );
    }

    @PatchMapping("/{senderId}/reject")
    public ResponseEntity<?> rejectFriendRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String senderId
    ) {
        friendRequestService.rejectFriendRequest(
                senderId,
                principal.getId()
        );

        return ResponseEntity.ok(
                Map.of("message", "Đã từ chối lời mời kết bạn")
        );
    }

    @PatchMapping("/{senderId}/accept")
    public ResponseEntity<?> acceptFriendRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String senderId
    ) {
        friendRequestService.acceptFriendRequest(
                senderId,
                principal.getId()
        );

        return ResponseEntity.ok(
                Map.of("message", "Đã chấp nhận lời mời kết bạn")
        );
    }
}