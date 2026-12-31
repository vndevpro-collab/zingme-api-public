package com.zingme.online.friends.repository;

import com.zingme.online.friends.model.Friendship;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FriendshipRepository
        extends JpaRepository<Friendship, String> {

    boolean existsByUser_IdAndFriend_Id(
            String userId,
            String friendId
    );

    Optional<Friendship> findByUser_IdAndFriend_Id(
            String userId,
            String friendId
    );

    List<Friendship> findByUser_Id(String userId);

    void deleteByUser_IdAndFriend_Id(
            String userId,
            String friendId
    );
    @Query("""
    SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END
    FROM Friendship f
    WHERE
        (f.user.id = :userId AND f.friend.id = :targetUserId)
        OR
        (f.user.id = :targetUserId AND f.friend.id = :userId)
""")
    boolean existsFriendshipBetween(
            @Param("userId") String userId,
            @Param("targetUserId") String targetUserId
    );
    @Modifying
    @Query("""
    DELETE FROM Friendship f
    WHERE
        (f.user.id = :userId AND f.friend.id = :friendId)
        OR
        (f.user.id = :friendId AND f.friend.id = :userId)
""")
    void deleteBothDirections(
            @Param("userId") String userId,
            @Param("friendId") String friendId
    );

    @Query(
            value = """
        SELECT
            u.id AS id,
            u.username AS username,
            u.fullname AS fullname,
            u.avatar AS avatar,
            u.online AS online,
            u.lastSeen AS lastSeen,
            u.isVerifiedBadge AS isVerifiedBadge
        FROM Friendship f
        JOIN f.friend u
        WHERE f.user.id = :userId
        AND (
            :search IS NULL
            OR TRIM(:search) = ''
            OR LOWER(u.fullname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
        )
        ORDER BY u.fullname ASC
    """,
            countQuery = """
        SELECT COUNT(f)
        FROM Friendship f
        JOIN f.friend u
        WHERE f.user.id = :userId
        AND (
            :search IS NULL
            OR TRIM(:search) = ''
            OR LOWER(u.fullname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
        )
    """
    )
    Page<FriendInfo> findFriends(
            @Param("userId") String userId,
            @Param("search") String search,
            Pageable pageable
    );
}