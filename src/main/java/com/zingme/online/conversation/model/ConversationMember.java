
package com.zingme.online.conversation.model;

import com.zingme.online.users.model.Users;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "conversation_members",
        indexes = {
                @Index(
                        name = "idx_cm_conversation_user",
                        columnList = "conversationId, userId"
                ),
                @Index(
                        name = "idx_cm_user_conversation",
                        columnList = "userId, conversationId"
                )
        }
)
@Getter
@Setter
public class ConversationMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime joinedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversationId")
    private Conversation conversation;

    @Column(name = "userId", nullable = false)
    private String userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "userId",
            insertable = false,
            updatable = false
    )
    private Users user;
}
