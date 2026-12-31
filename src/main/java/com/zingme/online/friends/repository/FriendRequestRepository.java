package com.zingme.online.friends.repository;

import com.zingme.online.friends.model.FriendRequest;
import com.zingme.online.friends.model.FriendRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FriendRequestRepository
        extends JpaRepository<FriendRequest, String> {

    Optional<FriendRequest> findBySender_IdAndReceiver_IdAndStatus(
            String senderId,
            String receiverId,
            FriendRequestStatus status
    );

    List<FriendRequest> findByReceiver_IdAndStatusOrderByCreatedAtDesc(
            String receiverId,
            FriendRequestStatus status
    );

    List<FriendRequest> findBySender_IdAndStatusOrderByCreatedAtDesc(
            String senderId,
            FriendRequestStatus status
    );

    boolean existsBySender_IdAndReceiver_IdAndStatus(
            String senderId,
            String receiverId,
            FriendRequestStatus status
    );
    @Query("""
    SELECT CASE WHEN COUNT(fr) > 0 THEN true ELSE false END
    FROM FriendRequest fr
    WHERE fr.status = :status
    AND (
        (fr.sender.id = :userId AND fr.receiver.id = :targetId)
        OR
        (fr.sender.id = :targetId AND fr.receiver.id = :userId)
    )
""")
    boolean existsPendingBetweenUsers(
            @Param("userId") String userId,
            @Param("targetId") String targetId,
            @Param("status") FriendRequestStatus status
    );

    @Query("""
    SELECT fr
    FROM FriendRequest fr
    WHERE fr.status = :status
    AND (
        (fr.sender.id = :userId AND fr.receiver.id = :targetId)
        OR
        (fr.sender.id = :targetId AND fr.receiver.id = :userId)
    )
""")
    Optional<FriendRequest> findPendingBetweenUsers(
            @Param("userId") String userId,
            @Param("targetId") String targetId,
            @Param("status") FriendRequestStatus status
    );

    @Query("""
    SELECT
        fr.id AS id,
        sender.id AS senderId
    FROM FriendRequest fr
    JOIN fr.sender sender
    JOIN fr.receiver receiver
    WHERE
        (
            (sender.id = :userId AND receiver.id = :targetId)
            OR
            (sender.id = :targetId AND receiver.id = :userId)
        )
        AND fr.status = :status
""")
    Optional<PendingFriendRequestInfo> findPendingRequestInfo(
            @Param("userId") String userId,
            @Param("targetId") String targetId,
            @Param("status") FriendRequestStatus status
    );

    @Query(
            value = """
        SELECT
            fr.id AS requestId,
            fr.createdAt AS createdAt,
            u.id AS userId,
            u.username AS username,
            u.fullname AS fullname,
            u.avatar AS avatar,
            u.online AS online,
            u.isVerifiedBadge AS isVerifiedBadge
        FROM FriendRequest fr
        JOIN fr.sender u
        WHERE fr.receiver.id = :userId
        AND fr.status = :status
        ORDER BY fr.createdAt DESC
    """,
            countQuery = """
        SELECT COUNT(fr)
        FROM FriendRequest fr
        WHERE fr.receiver.id = :userId
        AND fr.status = :status
    """
    )
    Page<FriendRequestUserInfo> findIncomingRequests(
            @Param("userId") String userId,
            @Param("status") FriendRequestStatus status,
            Pageable pageable
    );

    @Query(
            value = """
        SELECT
            fr.id AS requestId,
            fr.createdAt AS createdAt,
            u.id AS userId,
            u.username AS username,
            u.fullname AS fullname,
            u.avatar AS avatar,
            u.online AS online,
            u.isVerifiedBadge AS isVerifiedBadge
        FROM FriendRequest fr
        JOIN fr.receiver u
        WHERE fr.sender.id = :userId
        AND fr.status = :status
        ORDER BY fr.createdAt DESC
    """,
            countQuery = """
        SELECT COUNT(fr)
        FROM FriendRequest fr
        WHERE fr.sender.id = :userId
        AND fr.status = :status
    """
    )
    Page<FriendRequestUserInfo> findOutgoingRequests(
            @Param("userId") String userId,
            @Param("status") FriendRequestStatus status,
            Pageable pageable
    );
}
