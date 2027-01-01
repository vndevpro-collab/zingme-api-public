package com.zingme.online.messages.repository;

import com.zingme.online.messages.model.Messages;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Messages, String> {

    List<Messages> findByConversation_IdOrderByCreatedAtDesc(
            String conversationId,
            Pageable pageable
    );

    List<Messages> findByGroup_IdOrderByCreatedAtDesc(
            String groupId,
            Pageable pageable
    );

    boolean existsBySender_IdAndReceiver_Id(
            String senderId,
            String receiverId
    );

    @Query("""
        SELECT m
        FROM Messages m
        WHERE
            (m.sender.id = :userA AND m.receiver.id = :userB)
            OR
            (m.sender.id = :userB AND m.receiver.id = :userA)
        ORDER BY m.createdAt DESC, m.id DESC
    """)
    List<Messages> findMessagesBetweenUsers(
            @Param("userA") String userA,
            @Param("userB") String userB,
            Pageable pageable
    );

    long countByReceiver_IdAndIsReadFalse(String receiverId);

    List<Messages> findTop1ByConversation_IdOrderByCreatedAtDesc(
            String conversationId
    );



    @Query("""
        SELECT m
        FROM Messages m
        JOIN FETCH m.sender s
        JOIN FETCH m.receiver r
        WHERE m.id = :messageId
    """)
    Optional<Messages> findMessageWithUsers(
            @Param("messageId") String messageId
    );

    @Query("""
        SELECT m
        FROM Messages m
        JOIN FETCH m.sender s
        WHERE m.id = :messageId
    """)
    Optional<Messages> findForwardMessageById(
            @Param("messageId") String messageId
    );
    //message between 2 user:
    @Query("""
    SELECT DISTINCT m
    FROM Messages m
    LEFT JOIN FETCH m.sender sender
    LEFT JOIN FETCH m.receiver receiver
    LEFT JOIN FETCH m.replyTo replyTo
    LEFT JOIN FETCH replyTo.sender replySender
    LEFT JOIN FETCH m.forwardFromUser forwardFromUser
    WHERE (
        (sender.id = :userAId AND receiver.id = :userBId)
        OR
        (sender.id = :userBId AND receiver.id = :userAId)
    )
    AND (
        m.deletedBy IS NULL
        OR FUNCTION('JSON_CONTAINS', m.deletedBy, :currentUserJson) = 0
    )
    AND (
        :cursorCreatedAt IS NULL
        OR m.createdAt < :cursorCreatedAt
        OR (
            m.createdAt = :cursorCreatedAt
            AND m.id < :cursorId
        )
    )
    ORDER BY m.createdAt DESC, m.id DESC
""")
    List<Messages> findConversationMessages(
            @Param("userAId") String userAId,
            @Param("userBId") String userBId,
            @Param("currentUserJson") String currentUserJson,
            @Param("cursorCreatedAt") LocalDateTime cursorCreatedAt,
            @Param("cursorId") String cursorId,
            Pageable pageable
    );

    @Modifying
    @Query("""
    UPDATE Messages m
    SET m.isRead = true
    WHERE m.id IN :messageIds
      AND m.receiver.id = :userId
      AND m.isRead = false
""")
    int markMessagesAsRead(
            @Param("messageIds") List<String> messageIds,
            @Param("userId") String userId
    );


    @Query("""
    SELECT m FROM Messages m
    LEFT JOIN FETCH m.sender
    LEFT JOIN FETCH m.receiver
    WHERE m.sender.id = :userId
       OR m.receiver.id = :userId
    ORDER BY m.createdAt DESC
""")
    List<Messages> findChatListMessages(
            @Param("userId") String userId
    );



}