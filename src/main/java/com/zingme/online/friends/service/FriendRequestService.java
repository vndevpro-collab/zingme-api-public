package com.zingme.online.friends.service;

import com.zingme.online.friends.model.FriendRequest;
import com.zingme.online.friends.model.FriendRequestStatus;
import com.zingme.online.friends.model.Friendship;
import com.zingme.online.friends.repository.FriendRequestRepository;
import com.zingme.online.friends.repository.FriendshipRepository;
import com.zingme.online.notification_gateways.service.NotificationGetawayService;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class FriendRequestService {
    private final FriendRequestRepository friendRequestRepository;
    private  final UsersRepository usersRepository;
    private  final FriendsService friendsService;
    private  final NotificationGetawayService notificationGetawayService;
    private  final FriendshipRepository friendshipRepository;


    public FriendRequest sendFriendRequest(
            String senderId,
            String receiverId
    ) {
        if (senderId.equals(receiverId)) {
            throw new IllegalArgumentException(
                    "Không thể kết bạn với chính mình"
            );
        }

        if (friendsService.isFriend(senderId, receiverId)) {
            throw new IllegalArgumentException(
                    "Hai người đã là bạn bè"
            );
        }

        boolean existed = friendRequestRepository
                .existsPendingBetweenUsers(senderId, receiverId, FriendRequestStatus.PENDING);

        if (existed) {
            throw new IllegalArgumentException(
                    "Đã tồn tại lời mời kết bạn"
            );
        }

        Users sender = usersRepository.findById(senderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy người gửi")
                );

        Users receiver = usersRepository.findById(receiverId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy người nhận")
                );

        FriendRequest request = new FriendRequest();
        request.setSender(sender);
        request.setReceiver(receiver);
        request.setStatus(FriendRequestStatus.PENDING);

        FriendRequest saved = friendRequestRepository.save(request);

//        profileRedisService.invalidateProfileById(senderId);
//        profileRedisService.invalidateProfileById(receiverId);

        notificationGetawayService.sendFriendRequestNotification(
                receiverId,
                sender.getId(),
                sender.getFullname(),
                sender.getUsername()
        );

        notificationGetawayService.addFriendRequestNotification(
                senderId,
                receiverId,
                sender.getFullname()
        );

        return saved;
    }

    public void cancelFriendRequest(
            String senderId,
            String receiverId
    ) {
        FriendRequest request = friendRequestRepository
                .findBySender_IdAndReceiver_IdAndStatus(
                        senderId,
                        receiverId,
                        FriendRequestStatus.PENDING
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy lời mời kết bạn"
                        )
                );

        friendRequestRepository.delete(request);
    }

    @Transactional
    public void rejectFriendRequest(
            String senderId,
            String receiverId
    ) {
        FriendRequest request = friendRequestRepository
                .findBySender_IdAndReceiver_IdAndStatus(
                        senderId,
                        receiverId,
                        FriendRequestStatus.PENDING
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy lời mời kết bạn"
                        )
                );

        request.setStatus(FriendRequestStatus.REJECTED);

    }

    @Transactional
    public void acceptFriendRequest(
            String senderId,
            String receiverId
    ) {
        FriendRequest request = friendRequestRepository
                .findBySender_IdAndReceiver_IdAndStatus(
                        senderId,
                        receiverId,
                        FriendRequestStatus.PENDING
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Không tìm thấy yêu cầu"
                        )
                );

        if (!request.getReceiver().getId().equals(receiverId)) {
            throw new SecurityException(
                    "Bạn không có quyền chấp nhận lời mời này"
            );
        }

        if (friendshipRepository.existsByUser_IdAndFriend_Id(
                senderId,
                receiverId
        )) {
            throw new IllegalArgumentException(
                    "Hai người đã là bạn bè"
            );
        }

        request.setStatus(FriendRequestStatus.ACCEPTED);

        Friendship friendship1 = new Friendship();
        friendship1.setUser(request.getSender());
        friendship1.setFriend(request.getReceiver());

        Friendship friendship2 = new Friendship();
        friendship2.setUser(request.getReceiver());
        friendship2.setFriend(request.getSender());

        friendshipRepository.saveAll(
                java.util.List.of(friendship1, friendship2)
        );

    }

}
