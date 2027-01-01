package com.zingme.online.posts.model;

import com.zingme.online.users.model.Users;
import com.zingme.online.groups.model.Groups;
import com.zingme.online.category_posts.model.CategoryPost;
import com.zingme.online.comments.model.Comments;
import com.zingme.online.reactions.model.Reaction;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(
        name = "posts",
        indexes = {
                @Index(
                        name = "idx_posts_user_createdAt",
                        columnList = "userId, createdAt"
                ),

                @Index(
                        name = "idx_posts_group_createdAt",
                        columnList = "groupId, createdAt"
                ),

                @Index(
                        name = "idx_posts_group_user_createdAt",
                        columnList = "groupId, userId, createdAt"
                ),

                @Index(
                        name = "idx_posts_category_createdAt",
                        columnList = "categoryId, createdAt"
                ),

                @Index(
                        name = "idx_posts_moderation_createdAt",
                        columnList = "moderationStatus, createdAt"
                ),

                @Index(
                        name = "idx_posts_createdAt",
                        columnList = "createdAt"
                )
        }
)
@Getter
@Setter
public class Posts {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(columnDefinition = "TEXT")
    private String title;

    @Column(columnDefinition = "LONGTEXT")
    private String content;

    @Column(columnDefinition = "TEXT")
    private String urlFriendly;

    @Column(nullable = false)
    private Boolean isAnonymous = false;

    private String imageUrl;

    private String ipAddress;

    private String userAgent;

    private String status = "private";

    @Column(nullable = false)
    private String moderationStatus = "pending";

    @Column(columnDefinition = "TEXT")
    private String blockReason;

    @Column(nullable = false)
    private Long views = 0L;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "posts_editors",
            joinColumns = @JoinColumn(name = "postsId"),
            inverseJoinColumns = @JoinColumn(name = "userId")
    )
    private Set<Users> editors = new HashSet<>();

    @OneToMany(mappedBy = "post", fetch = FetchType.LAZY)
    private List<Comments> comments;

    @OneToMany(mappedBy = "post", fetch = FetchType.LAZY)
    private List<Reaction> reactions;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId")
    private Users user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updatedById")
    private Users updatedBy;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "posts_allowed_groups",
            joinColumns = @JoinColumn(name = "postId"),
            inverseJoinColumns = @JoinColumn(name = "groupId")
    )
    private Set<Groups> allowedGroups = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoryId")
    private CategoryPost category;

    @OneToMany(
            mappedBy = "post",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL
    )
    private List<PostImage> images;

    @ManyToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinTable(
            name = "posts_tags",
            joinColumns = @JoinColumn(name = "postsId"),
            inverseJoinColumns = @JoinColumn(name = "tagsId")
    )
    private Set<Tag> tags = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "groupId")
    private Groups group;
}