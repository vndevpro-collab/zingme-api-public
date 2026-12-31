package com.zingme.online.friends.service;

import com.zingme.online.friends.model.FriendRequest;
import com.zingme.online.friends.model.FriendRequestStatus;
import com.zingme.online.friends.model.Friendship;
import com.zingme.online.friends.repository.FriendInfo;
import com.zingme.online.friends.repository.FriendRequestRepository;
import com.zingme.online.friends.repository.FriendshipRepository;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FriendsService {

    private final FriendRequestRepository friendRequestRepository;
    private final FriendshipRepository friendshipRepository;
    private final UsersRepository usersRepository;

//    private final ProfileRedisService profileRedisService;
//    private final NotificationQueueService notificationQueueService;
//    private final NotificationGatewayService notificationGatewayService;


    public boolean isFriend(String userId, String targetUserId) {
        return friendshipRepository.existsFriendshipBetween(
                userId,
                targetUserId
        );
    }


    public Page<FriendInfo> getFriends(
            String userId,
            int page,
            int limit,
            String search
    ) {
        int safePage = Math.max(1, page);
        int safeLimit = Math.max(1, limit);

        Pageable pageable = PageRequest.of(
                safePage - 1,
                safeLimit
        );

        return friendshipRepository.findFriends(
                userId,
                search == null || search.isBlank() ? null : search.trim(),
                pageable
        );
    }
}