package com.zingme.online.groups.service;

import com.zingme.online.groups.model.Groups;
import com.zingme.online.groups.repository.GroupsRepository;
import com.zingme.online.groups.repository.GroupJoinRequestRepository;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupMemberService {

    private final GroupsRepository groupsRepository;
    private final UsersRepository usersRepository;
    private final GroupJoinRequestRepository groupJoinRequestRepository;
    private final GroupMemberHelperService groupMemberHelperService;

    @Transactional
    public void addMembers(
            String groupId,
            List<String> userIds,
            String currentUserId
    ) {
        groupMemberHelperService.requireGroupAdmin(
                groupId,
                currentUserId
        );

        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        for (String userId : userIds) {

            Users user = usersRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "User not found: " + userId
                    ));

            boolean alreadyMember =
                    groupsRepository.existsByIdAndMembers_Id(
                            groupId,
                            userId
                    );

            if (alreadyMember) {
                continue;
            }

            group.getMembers().add(user);

            groupJoinRequestRepository.deleteByGroup_IdAndUser_Id(
                    groupId,
                    userId
            );
        }

        // Dirty checking sẽ cập nhật join table khi transaction commit.
    }

    @Transactional
    public void removeMember(
            String groupId,
            String targetUserId,
            String currentUserId
    ) {
        groupMemberHelperService.requireGroupAdmin(
                groupId,
                currentUserId
        );

        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        if (group.getAdmin() != null
                && group.getAdmin().getId().equals(targetUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot remove the primary group admin"
            );
        }

        Users targetUser = usersRepository.findById(targetUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        boolean removed = group.getMembers().removeIf(
                member -> member.getId().equals(targetUserId)
        );

        if (!removed) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User is not a member of this group"
            );
        }

        groupJoinRequestRepository.deleteByGroup_IdAndUser_Id(
                groupId,
                targetUserId
        );
    }

    @Transactional
    public void leaveGroup(String groupId, String userId) {
        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        if (group.getAdmin() != null
                && group.getAdmin().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Primary admin cannot leave the group"
            );
        }

        boolean removed = group.getMembers().removeIf(
                member -> member.getId().equals(userId)
        );

        if (!removed) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "You are not a member of this group"
            );
        }
    }

    // Lấy danh sách thành viên
    @Transactional(readOnly = true)
    public List<Users> getMembers(String groupId) {
        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        return List.copyOf(group.getMembers());
    }
}