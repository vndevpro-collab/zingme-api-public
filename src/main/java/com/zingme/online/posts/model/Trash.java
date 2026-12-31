package com.zingme.online.posts.model;

import com.zingme.online.common.SimpleArrayConverter;
import com.zingme.online.users.model.Users;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "trash")
@Getter
@Setter
public class Trash {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(columnDefinition = "TEXT")
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    private String imageUrl;

    private String status;

    @Column(columnDefinition = "TEXT")
    private String urlFriendly;

    @Column(nullable = false)
    private Boolean isAnonymous = false;

    @Column(nullable = false)
    private String moderationStatus = "pending";

    @Column(columnDefinition = "TEXT")
    private String blockReason;

    @Column(nullable = false)
    private Long views = 0L;

    @Convert(converter = SimpleArrayConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> editors;

    @Convert(converter = SimpleArrayConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> allowedGroups;

    @Column(columnDefinition = "CHAR(36)")
    private String categoryId;

    @Convert(converter = SimpleArrayConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> parts;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deletedById")
    private Users deletedBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime deletedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime postedAt;
}