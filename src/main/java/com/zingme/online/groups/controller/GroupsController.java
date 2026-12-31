package com.zingme.online.groups.controller;

import com.zingme.online.groups.dto.CreateGroupRequest;
import com.zingme.online.groups.dto.GroupResponse;
import com.zingme.online.groups.dto.UpdateGroupRequest;
import com.zingme.online.groups.service.GroupsService;
import com.zingme.online.security.dto.UserPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
public class GroupsController {

    private final GroupsService groupsService;

    @PostMapping
    public GroupResponse createGroup(
            @Valid @RequestBody CreateGroupRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return groupsService.createGroup(
                request,
                principal.getId()
        );
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String groupId
    ) {
        return groupsService.getGroup(
                groupId,
                principal.getId()
        );
    }

    @GetMapping
    public Page<GroupResponse> getAllGroups(Pageable pageable) {
        return groupsService.getAllGroups(pageable);
    }

    @GetMapping("/joined")
    public Page<GroupResponse> getJoinedGroups(
            @AuthenticationPrincipal UserPrincipal principal,
            Pageable pageable
    ) {
        return groupsService.getGroupsJoinedByUser(
                principal.getId(),
                pageable
        );
    }

    @PatchMapping("/{groupId}")
    public GroupResponse updateGroup(
            @PathVariable String groupId,
            @Valid @RequestBody UpdateGroupRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return groupsService.updateGroup(
                groupId,
                request,
                principal.getId()
        );
    }

    @DeleteMapping("/{groupId}")
    public void deleteGroup(
            @PathVariable String groupId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        groupsService.deleteGroup(
                groupId,
                principal.getId()
        );
    }
}