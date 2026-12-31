
package com.zingme.online.groups.model;

import com.zingme.online.category_groups.model.CategoryGroup;
import com.zingme.online.images.model.Images;
import com.zingme.online.messages.model.Messages;
import com.zingme.online.posts.model.Posts;
import com.zingme.online.roles.model.Roles;
import com.zingme.online.users.model.Users;
import com.zingme.online.videos.model.Videos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "`groups`",
        indexes = {
                @Index(
                        name = "uq_groups_parent_name",
                        columnList = "parentGroupId, name",
                        unique = true
                ),
                @Index(
                        name = "idx_groups_category_group",
                        columnList = "category_group"
                )
        }
)
@Getter
@Setter
public class Groups {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = true)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupStatus status = GroupStatus.PRIVATE;

    @ManyToMany(fetch = FetchType.LAZY)
    private Set<Users> members = new HashSet<>();

    @Column(nullable = true)
    private Boolean isAllowViewNoiQuy = false;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable
    private Set<Users> pendingRequests = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable
    private Set<Roles> allowedRoles = new HashSet<>();

    @OneToMany(mappedBy = "group", fetch = FetchType.LAZY)
    private Set<Videos> videos = new HashSet<>();

    @OneToMany(mappedBy = "group", fetch = FetchType.LAZY)
    private Set<Images> images = new HashSet<>();

    @OneToMany(mappedBy = "group", fetch = FetchType.LAZY)
    private Set<Posts> posts = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable
    private Set<Users> admins = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable
    private Set<Users> moderators = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adminId", nullable = false)
    private Users admin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoryGroupId")
    private CategoryGroup categoryGroup;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parentGroupId")
    private Groups parentGroup;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "parentGroup", fetch = FetchType.LAZY)
    private Set<Groups> subGroups = new HashSet<>();

    @OneToMany(mappedBy = "group", fetch = FetchType.LAZY)
    private Set<GroupJoinRequest> joinRequests = new HashSet<>();

    @OneToMany(mappedBy = "group", fetch = FetchType.LAZY)
    private Set<Messages> messages = new HashSet<>();
}
