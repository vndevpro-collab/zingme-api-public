package com.zingme.online.messages.repository;

import com.zingme.online.messages.model.Messages;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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

    // Kiểm tra tin nhắn giữa hai user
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

}