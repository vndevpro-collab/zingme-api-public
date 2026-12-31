package com.zingme.online.friends.model;

import com.zingme.online.users.model.Users;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "friend_requests",
        indexes = {
                @Index(
                        name = "idx_friend_requests_sender_receiver_status",
                        columnList = "sender_id, receiver_id, status"
                ),
                @Index(
                        name = "idx_friend_requests_receiver_sender_status",
                        columnList = "receiver_id, sender_id, status"
                ),
                @Index(
                        name = "idx_friend_requests_receiver_status_created",
                        columnList = "receiver_id, status, createdAt"
                ),
                @Index(
                        name = "idx_friend_requests_sender_status_created",
                        columnList = "sender_id, status, createdAt"
                )
        }
)
@Getter
@Setter
public class FriendRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "sender_id",
            referencedColumnName = "id",
            foreignKey = @ForeignKey(
                    foreignKeyDefinition = "FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE"
            )
    )
    private Users sender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "receiver_id",
            referencedColumnName = "id",
            foreignKey = @ForeignKey(
                    foreignKeyDefinition = "FOREIGN KEY (receiver_id) REFERENCES users(id) ON DELETE CASCADE"
            )
    )
    private Users receiver;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private FriendRequestStatus status = FriendRequestStatus.PENDING;

    @CreationTimestamp
    @Column(name = "createdAt", nullable = false, updatable = false)
    private Instant createdAt;
}