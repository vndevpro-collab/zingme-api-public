package com.zingme.online.friends.model;

import com.zingme.online.users.model.Users;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "friendships",
        indexes = {
                @Index(
                        name = "uq_friendships_user_friend",
                        columnList = "user_id, friend_id",
                        unique = true
                ),
                @Index(
                        name = "idx_friendships_friend_user",
                        columnList = "friend_id, user_id"
                )
        }
)
@Getter
@Setter
public class Friendship {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            referencedColumnName = "id",
            foreignKey = @ForeignKey(
                    foreignKeyDefinition = "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
            )
    )
    private Users user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "friend_id",
            referencedColumnName = "id",
            foreignKey = @ForeignKey(
                    foreignKeyDefinition = "FOREIGN KEY (friend_id) REFERENCES users(id) ON DELETE CASCADE"
            )
    )
    private Users friend;

    @CreationTimestamp
    @Column(name = "createdAt", nullable = false, updatable = false)
    private Instant createdAt;
}