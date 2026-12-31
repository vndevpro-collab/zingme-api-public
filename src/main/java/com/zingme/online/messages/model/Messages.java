
package com.zingme.online.messages.model;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zingme.online.conversation.model.Conversation;
import com.zingme.online.users.model.Users;
import com.zingme.online.groups.model.Groups;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(
        name = "messages",
        indexes = {
                @Index(
                        name = "idx_messages_conversation_created_id",
                        columnList = "conversationId, createdAt, id"
                ),

                @Index(
                        name = "idx_messages_group_created_id",
                        columnList = "groupId, createdAt, id"
                ),

                @Index(
                        name = "idx_messages_sender_created_id",
                        columnList = "senderId, createdAt, id"
                ),

                @Index(
                        name = "idx_messages_receiver_created_id",
                        columnList = "receiverId, createdAt, id"
                ),

                @Index(
                        name = "idx_messages_receiver_isRead",
                        columnList = "receiverId, isRead"
                ),

                @Index(
                        name = "idx_messages_group_isPinned_pinOrder",
                        columnList = "groupId, isPinned, pinOrder"
                )
        }
)
@Getter
@Setter
public class Messages {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(columnDefinition = "LONGTEXT")
    private String content;

    @Column(length = 20, nullable = false)
    private String type = "text";

    @Column(length = 500)
    private String mediaUrl;

    private Boolean isEdited;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<String> deletedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "senderId")
    private Users sender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiverId")
    private Users receiver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "forwardFromUserId")
    private Users forwardFromUser;

    @Column(nullable = false)
    private Boolean isRead = false;

    @Column(name = "replyToId")
    private String replyToId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "replyToId",
            insertable = false,
            updatable = false
    )
    private Messages replyTo;

    @Column(nullable = false)
    private Boolean isForwarded = false;

    @Column(nullable = false)
    private Boolean isPinned = false;

    private LocalDateTime pinnedAt;

    @Column(nullable = false)
    private Integer pinOrder = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "groupId")
    private Groups group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversationId")
    private Conversation conversation;

    @Column(name = "groupId", insertable = false, updatable = false)
    private String groupId;

    @Column(nullable = false)
    private Boolean isRecalled = false;
}
