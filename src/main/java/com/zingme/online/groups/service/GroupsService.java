package com.zingme.online.groups.service;

import com.zingme.online.groups.dto.CreateGroupRequest;
import com.zingme.online.groups.dto.GroupResponse;
import com.zingme.online.groups.dto.UpdateGroupRequest;
import com.zingme.online.groups.model.Groups;
import com.zingme.online.groups.repository.GroupsRepository;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class GroupsService {

    private final GroupsRepository groupsRepository;
    private final UsersRepository usersRepository;
    private final GroupMemberHelperService groupMemberHelperService;

    @Transactional
    public GroupResponse createGroup(
            CreateGroupRequest request,
            String userId
    ) {
        Users user = usersRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        Groups group = new Groups();

        group.setName(request.getName().trim());
        group.setDescription(request.getDescription());
        group.setAdmin(user);

        // Người tạo group cũng là thành viên
        group.getMembers().add(user);

        Groups saved = groupsRepository.save(group);

        return GroupResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroup(String groupId, String userId) {

        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        boolean isMember =
                groupMemberHelperService.isMember(groupId, userId);

        if (!isMember) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không phải thành viên của nhóm"
            );
        }

        return GroupResponse.from(group);
    }

    @Transactional(readOnly = true)
    public Page<GroupResponse> getAllGroups(Pageable pageable) {
        return groupsRepository.findAll(pageable)
                .map(GroupResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<GroupResponse> getGroupsJoinedByUser(
            String userId,
            Pageable pageable
    ) {
        return groupsRepository
                .findGroupsJoinedByUser(userId, pageable)
                .map(GroupResponse::from);
    }

    @Transactional
    public GroupResponse updateGroup(
            String groupId,
            UpdateGroupRequest request,
            String userId
    ) {
        groupMemberHelperService.requireGroupAdmin(groupId, userId);

        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        if (request.getName() != null) {
            group.setName(request.getName().trim());
        }

        if (request.getDescription() != null) {
            group.setDescription(request.getDescription());
        }

        return GroupResponse.from(group);
    }

    @Transactional
    public void deleteGroup(String groupId, String userId) {
        groupMemberHelperService.requireGroupAdmin(groupId, userId);

        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        groupsRepository.delete(group);
    }
}