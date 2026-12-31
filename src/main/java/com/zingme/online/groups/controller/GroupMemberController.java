package com.zingme.online.groups.controller;

import com.zingme.online.groups.dto.AddMembersRequest;
import com.zingme.online.groups.dto.RemoveMemberRequest;
import com.zingme.online.groups.service.GroupMemberService;
import com.zingme.online.security.dto.UserPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/members")
@RequiredArgsConstructor
public class GroupMemberController {

    private final GroupMemberService groupMemberService;

    @PostMapping
    public void addMembers(
            @PathVariable String groupId,
            @Valid @RequestBody AddMembersRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupMemberService.addMembers(
                groupId,
                request.getUserIds(),
                principal.getId()
        );
    }

    @DeleteMapping
    public void removeMember(
            @PathVariable String groupId,
            @Valid @RequestBody RemoveMemberRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupMemberService.removeMember(
                groupId,
                request.getUserId(),
                principal.getId()
        );
    }

    @PostMapping("/leave")
    public void leaveGroup(
            @PathVariable String groupId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupMemberService.leaveGroup(
                groupId,
                principal.getId()
        );
    }

    @GetMapping
    public List<String> getMembers(
            @PathVariable String groupId
    ) {
        return groupMemberService.getMembers(groupId)
                .stream()
                .map(user -> user.getId())
                .toList();
    }
}