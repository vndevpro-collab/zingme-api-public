package com.zingme.online.users.model;

import com.zingme.online.groups.model.GroupJoinRequest;
import com.zingme.online.groups.model.Groups;
import com.zingme.online.notifications.model.Notification;
import com.zingme.online.roles.model.Roles;
import com.zingme.online.upload_session.model.UploadSession;
import com.zingme.online.videos.model.Videos;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "users",
        indexes = {
                @Index(
                        name = "ft_users_name",
                        columnList = "fullname"
                ),
                @Index(
                        name = "uq_users_username",
                        columnList = "username",
                        unique = true
                ),
                @Index(
                        name = "uq_users_email",
                        columnList = "email",
                        unique = true
                )
        }
)

@Getter
@Setter
public class Users {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = true)
    private String email;

    @Column(nullable = true)
    private String password;

    @Column(nullable = true)
    private String fullname;

    @Column(nullable = true)
    private String avatar;

    @Column(nullable = true)
    private String bio;

    @Enumerated(EnumType.STRING)
    private AccountStatus accountStatus;

    @Column(name = "createdAt")
    private Instant createdAt;

    @Column(name = "passwordChangedAt", nullable = true)
    private Instant passwordChangedAt;

    @Column(name = "otp", length = 10)
    private String otp;

    @Column(name = "otpExpiry")
    private Instant otpExpiry;

    @Column(name = "lastSeen")
    private Instant lastSeen;

    @Column(name = "twoFactorSecret")
    private String twoFactorSecret;

    @Enumerated(EnumType.STRING)
    @Column(nullable = true, length = 20)
    private UserPlan plan = UserPlan.free;

    @Column(name = "isTwoFactorEnabled", nullable = false)
    private Boolean isTwoFactorEnabled = false;

    @Column(name = "activateEmail", nullable = true)
    private Boolean activateEmail = true;

    @Column(name = "isPro", nullable = true)
    private Boolean isPro = false;

    @Column(name = "isVerifiedBadge", nullable = false)
    private Boolean isVerifiedBadge = false;

    @Column(name = "otpAttempts", nullable = false)
    private Integer otpAttempts = 0;

    @Column(name = "isBot", nullable = true)
    private Boolean isBot = false;

    @Column(name = "verified", nullable = true)
    private Boolean verified = false;

    @Column(name = "otpLockUntil")
    private Instant otpLockUntil;

    @Column(name = "date")
    private Instant date;

    @Column(name = "online", nullable = true)
    private Boolean online = false;

    @Column(name = "backupCodeFailedAttempts", nullable = false)
    private Integer backupCodeFailedAttempts = 0;

    @Column(name = "backupCodeLockUntil")
    private Instant backupCodeLockUntil;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role = UserRole.USER;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "userId"),
            inverseJoinColumns = @JoinColumn(name = "roleId")
    )
    private Set<Roles> roles = new HashSet<>();


    @ManyToMany(mappedBy = "members", fetch = FetchType.LAZY)
    private Set<Groups> groups = new HashSet<>();

    @ManyToMany(mappedBy = "admins", fetch = FetchType.LAZY)
    private Set<Groups> adminGroups = new HashSet<>();

    @ManyToMany(mappedBy = "moderators", fetch = FetchType.LAZY)
    private Set<Groups> modGroups = new HashSet<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private Set<GroupJoinRequest> joinRequests = new HashSet<>();


    @OneToMany(mappedBy = "uploadedBy", fetch = FetchType.LAZY)
    private Set<Videos> videos = new HashSet<>();

    @OneToMany(mappedBy = "updateBy", fetch = FetchType.LAZY)
    private Set<Videos> updatedVideos = new HashSet<>();

    @OneToMany(mappedBy = "videochecker", fetch = FetchType.LAZY)
    private Set<Videos> checkedVideos = new HashSet<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private Set<UploadSession> uploadSessions = new HashSet<>();
    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private Set<UserDevice> devices = new HashSet<>();
    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private Set<UserOtherInfo> otherInfo = new HashSet<>();
    @OneToMany(mappedBy = "sender", fetch = FetchType.LAZY)
    private Set<Notification> sentNotifications = new HashSet<>();

    @OneToMany(mappedBy = "receiver", fetch = FetchType.LAZY)
    private Set<Notification> receivedNotifications = new HashSet<>();

}
