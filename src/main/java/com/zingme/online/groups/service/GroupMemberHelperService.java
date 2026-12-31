package com.zingme.online.groups.service;

import com.zingme.online.groups.model.Groups;
import com.zingme.online.groups.repository.GroupsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class GroupMemberHelperService {

    private final GroupsRepository groupsRepository;

    public Groups getGroupOrThrow(String groupId) {
        return groupsRepository.findByIdWithAdmin(groupId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Group not found"
                ));
    }

    public boolean isMember(String groupId, String userId) {
        return groupsRepository.existsByIdAndMembers_Id(
                groupId,
                userId
        );
    }

    public boolean isGroupAdmin(String groupId, String userId) {
        Groups group = getGroupOrThrow(groupId);

        // Admin chính
        if (group.getAdmin() != null
                && group.getAdmin().getId().equals(userId)) {
            return true;
        }

        // Admin bổ sung
        return groupsRepository.existsByIdAndAdmins_Id(
                groupId,
                userId
        );
    }

    public void requireGroupAdmin(String groupId, String userId) {
        if (!isGroupAdmin(groupId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to manage this group"
            );
        }
    }

    public void requireMember(String groupId, String userId) {
        if (!isMember(groupId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not a member of this group"
            );
        }
    }
}