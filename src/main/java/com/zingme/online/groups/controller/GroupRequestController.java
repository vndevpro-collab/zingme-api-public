package com.zingme.online.groups.controller;

import com.zingme.online.groups.dto.JoinGroupRequest;
import com.zingme.online.groups.model.GroupJoinRequest;
import com.zingme.online.groups.service.GroupRequestService;
import com.zingme.online.security.dto.UserPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/requests")
@RequiredArgsConstructor
public class GroupRequestController {

    private final GroupRequestService groupRequestService;

    @PostMapping
    public void requestJoinGroup(
            @PathVariable String groupId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupRequestService.requestJoinGroup(
                groupId,
                principal.getId()
        );
    }

    // User hủy yêu cầu
    @DeleteMapping("/me")
    public void cancelJoinRequest(
            @PathVariable String groupId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupRequestService.cancelJoinRequest(
                groupId,
                principal.getId()
        );
    }

    @GetMapping
    public List<String> getPendingRequests(
            @PathVariable String groupId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return groupRequestService
                .getPendingRequests(groupId, principal.getId())
                .stream()
                .map(GroupJoinRequest::getId)
                .toList();
    }

    @PostMapping("/{targetUserId}/approve")
    public void approveJoinRequest(
            @PathVariable String groupId,
            @PathVariable String targetUserId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupRequestService.approveJoinRequest(
                groupId,
                targetUserId,
                principal.getId()
        );
    }

    @DeleteMapping("/{targetUserId}")
    public void rejectJoinRequest(
            @PathVariable String groupId,
            @PathVariable String targetUserId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupRequestService.rejectJoinRequest(
                groupId,
                targetUserId,
                principal.getId()
        );
    }
}