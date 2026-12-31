
package com.zingme.online.videos.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.zingme.online.groups.model.Groups;
import com.zingme.online.users.model.Users;
import com.zingme.online.upload_session.model.UploadSession;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "videos",
        indexes = {
                @Index(
                        name = "idx_videos_uploadedBy_status",
                        columnList = "uploadedById, status"
                ),
                @Index(
                        name = "idx_videos_group_uploadedAt",
                        columnList = "groupId, uploadedAt"
                ),
                @Index(
                        name = "idx_videos_group_uploadedBy_uploadedAt",
                        columnList = "groupId, uploadedById, uploadedAt"
                ),
                @Index(
                        name = "idx_videos_uploadedAt",
                        columnList = "uploadedAt"
                )
        }
)
@Getter
@Setter
public class Videos {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = true)
    private String titleNoSign;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String url;

    @Column(nullable = true)
    private String urlBackup;

    @Column(nullable = true)
    private Integer duration;

    @Column(nullable = true)
    private Integer price = 0;

    @Column(nullable = true)
    private String thumbnail;

    // JSON: [{resolution, url, size}]
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private JsonNode urls;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private JsonNode sizes;

    @Column(columnDefinition = "TEXT")
    private String size;

    @Column(nullable = true)
    private LocalDateTime markedAt;

    @Column(nullable = false)
    private String isApprove = "pending";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "videocheckerId")
    private Users videochecker;

    @Column(nullable = false)
    private String status = "processing";

    @Column(nullable = false)
    private String statusUpload = "private";

    @Column(columnDefinition = "TEXT")
    private String progressMessage;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploadedById", nullable = false)
    private Users uploadedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updateById")
    private Users updateBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "groupId")
    private Groups group;

    @OneToMany(mappedBy = "video", fetch = FetchType.LAZY)
    private java.util.Set<VideoDownloadHistory> downloads =
            new java.util.HashSet<>();

    @OneToOne(mappedBy = "video", fetch = FetchType.LAZY)
    private UploadSession uploadSession;
}
