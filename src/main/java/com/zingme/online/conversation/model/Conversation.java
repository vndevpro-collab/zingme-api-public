
package com.zingme.online.conversation.model;

import com.zingme.online.conversation.model.Conversation;
import com.zingme.online.messages.model.Messages;
import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "conversations",
        indexes = {
                @Index(
                        name = "idx_conversations_type",
                        columnList = "type"
                )
        }
)
@Getter
@Setter
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String type = "PRIVATE";

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "conversation", fetch = FetchType.LAZY)
    private List<Messages> messages = new ArrayList<>();

    @OneToMany(mappedBy = "conversation", fetch = FetchType.LAZY)
    private List<ConversationMember> members = new ArrayList<>();

    @Column(name = "lastMessageId")
    private String lastMessageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "lastMessageId",
            insertable = false,
            updatable = false
    )
    private Messages lastMessage;
}
