package com.zingme.online.conversation.repository;

import com.zingme.online.conversation.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConversationRepository
        extends JpaRepository<Conversation, String> {

    @Query("""
        SELECT c
        FROM Conversation c
        JOIN c.members m
        WHERE c.type = 'PRIVATE'
          AND m.userId IN (:user1Id, :user2Id)
        GROUP BY c
        HAVING COUNT(DISTINCT m.userId) = 2
    """)
    List<Conversation> findPrivateConversation(
            @Param("user1Id") String user1Id,
            @Param("user2Id") String user2Id
    );
}