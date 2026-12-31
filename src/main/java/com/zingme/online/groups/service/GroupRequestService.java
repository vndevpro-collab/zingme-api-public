package com.zingme.online.groups.service;

import com.zingme.online.groups.model.GroupJoinRequest;
import com.zingme.online.groups.model.Groups;
import com.zingme.online.groups.repository.GroupJoinRequestRepository;
import com.zingme.online.groups.repository.GroupsRepository;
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
public class GroupRequestService {

    private final GroupJoinRequestRepository groupJoinRequestRepository;
    private final GroupsRepository groupsRepository;
    private final UsersRepository usersRepository;

    private final GroupMemberHelperService groupMemberHelperService;
    private final GroupMemberService groupMemberService;

    @Transactional
    public void requestJoinGroup(String groupId, String userId) {

        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        boolean alreadyMember =
                groupsRepository.existsByIdAndMembers_Id(groupId, userId);

        if (alreadyMember) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You are already a member"
            );
        }

        boolean alreadyRequested =
                groupJoinRequestRepository.existsByGroup_IdAndUser_Id(
                        groupId,
                        userId
                );

        if (alreadyRequested) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Join request already exists"
            );
        }

        Users user = usersRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        GroupJoinRequest request = new GroupJoinRequest();

        request.setGroup(group);
        request.setUser(user);

        groupJoinRequestRepository.save(request);

        // TODO:
        // Gửi notification đến admin group sau khi transaction commit.
        // Ghi audit log.
    }

    // Hủy yêu cầu tham gia
    @Transactional
    public void cancelJoinRequest(String groupId, String userId) {

        GroupJoinRequest request =
                groupJoinRequestRepository
                        .findByGroup_IdAndUser_Id(groupId, userId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Join request not found"
                        ));

        groupJoinRequestRepository.delete(request);

        // TODO: Ghi audit log nếu cần.
    }

    // Admin duyệt yêu cầu
    @Transactional
    public void approveJoinRequest(
            String groupId,
            String targetUserId,
            String currentUserId
    ) {
        groupMemberHelperService.requireGroupAdmin(
                groupId,
                currentUserId
        );

        GroupJoinRequest request =
                groupJoinRequestRepository
                        .findByGroup_IdAndUser_Id(groupId, targetUserId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Join request not found"
                        ));

        // Thêm thành viên
        // Không gọi addMembers() ở đây vì addMembers() lại kiểm tra quyền,
        // nhưng vẫn có thể gọi nếu currentUserId là admin hợp lệ.
        Groups group = groupMemberHelperService.getGroupOrThrow(groupId);

        boolean alreadyMember =
                groupsRepository.existsByIdAndMembers_Id(
                        groupId,
                        targetUserId
                );

        if (!alreadyMember) {
            group.getMembers().add(request.getUser());
        }

        groupJoinRequestRepository.delete(request);

        // TODO:
        // Gửi notification cho người được duyệt sau khi transaction commit.
        // Ghi audit log.
    }

    // Admin từ chối yêu cầu
    @Transactional
    public void rejectJoinRequest(
            String groupId,
            String targetUserId,
            String currentUserId
    ) {
        groupMemberHelperService.requireGroupAdmin(
                groupId,
                currentUserId
        );

        GroupJoinRequest request =
                groupJoinRequestRepository
                        .findByGroup_IdAndUser_Id(groupId, targetUserId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Join request not found"
                        ));

        groupJoinRequestRepository.delete(request);

        // TODO:
        // Gửi notification từ chối.
        // Ghi audit log.
    }

    @Transactional(readOnly = true)
    public List<GroupJoinRequest> getPendingRequests(
            String groupId,
            String currentUserId
    ) {
        groupMemberHelperService.requireGroupAdmin(
                groupId,
                currentUserId
        );

        return groupJoinRequestRepository.findByGroup_Id(groupId);
    }
}