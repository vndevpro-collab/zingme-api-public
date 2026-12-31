package com.zingme.online.friends.service;

import com.zingme.online.friends.dto.FriendshipStatus;
import com.zingme.online.friends.model.FriendRequestStatus;
import com.zingme.online.friends.repository.FriendRequestRepository;
import com.zingme.online.friends.repository.FriendshipRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class FriendShipService {
    private final FriendshipRepository friendshipRepository;
    private  final FriendsService friendsService;
    private final FriendRequestRepository friendRequestRepository;

    public FriendshipStatus getFriendshipStatus(
            String userId,
            String targetUserId
    ) {
        if (friendsService.isFriend(userId, targetUserId)) {
            return FriendshipStatus.FRIEND;
        }

        var request = friendRequestRepository
                .findPendingBetweenUsers(userId, targetUserId, FriendRequestStatus.PENDING);

        if (request.isEmpty()) {
            return FriendshipStatus.NONE;
        }

        return request.get().getSender().getId().equals(userId)
                ? FriendshipStatus.SENT
                : FriendshipStatus.RECEIVED;
    }
    @Transactional
    public void unfriend(String userId, String friendId) {

        friendshipRepository.deleteBothDirections(
                userId,
                friendId
        );

    }
}