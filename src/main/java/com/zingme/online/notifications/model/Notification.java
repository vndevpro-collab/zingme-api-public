package com.zingme.online.notifications.model;

import com.zingme.online.notifications.converter.NotificationLevelConverter;
import com.zingme.online.notifications.converter.NotificationTypeConverter;
import com.zingme.online.notifications.enums.NotificationLevel;
import com.zingme.online.notifications.enums.NotificationType;
import com.zingme.online.users.model.Users;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "notifications",
        indexes = {
                @Index(
                        name = "idx_notifications_receiver_created",
                        columnList = "receiverId, createdAt"
                ),
                @Index(
                        name = "idx_notifications_receiver_isRead",
                        columnList = "receiverId, isRead"
                )
        }
)
@Getter
@Setter
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "senderId",
            nullable = true,
            foreignKey = @ForeignKey(name = "FK_notifications_sender")
    )
    private Users sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "receiverId",
            nullable = false,
            foreignKey = @ForeignKey(name = "FK_notifications_receiver")
    )
    private Users receiver;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = true)
    private String title;

    @Column(nullable = true)
    private String path;

    @Column(nullable = true, columnDefinition = "TEXT")
    private String groupId;

    @Convert(converter = NotificationTypeConverter.class)
    @Column(nullable = true)
    private NotificationType type;

    @Convert(converter = NotificationLevelConverter.class)
    @Column(nullable = false)
    private NotificationLevel level = NotificationLevel.INFO;

    @Column(nullable = false)
    private Boolean isRead = false;

    @CreationTimestamp
    @Column(name = "createdAt", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updatedAt", nullable = false)
    private Instant updatedAt;
}