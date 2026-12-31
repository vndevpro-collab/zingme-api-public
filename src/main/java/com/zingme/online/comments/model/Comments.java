package com.zingme.online.comments.model;

import com.zingme.online.reply.model.Reply;
import com.zingme.online.users.model.Users;
import com.zingme.online.posts.model.Posts;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "comments",
        indexes = {
                @Index(
                        name = "idx_comments_post_moderation_created",
                        columnList = "postId, moderationStatus, createdAt"
                ),
                @Index(
                        name = "idx_comments_user_created",
                        columnList = "userId, createdAt"
                )
        }
)
@Getter
@Setter
public class Comments {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String content;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String userAgent;

    @Column(nullable = false, length = 45)
    private String ipAddress;

    @Column(nullable = false)
    private String moderationStatus = "pending";

    @Column(columnDefinition = "TEXT")
    private String blockReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId")
    private Users user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "postId", nullable = false)
    private Posts post;

    @OneToMany(mappedBy = "comment", fetch = FetchType.LAZY)
    private List<Reply> replies = new ArrayList<>();

    @Column(nullable = false)
    private Integer replyCount = 0;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}