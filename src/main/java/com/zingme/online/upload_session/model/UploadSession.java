
package com.zingme.online.upload_session.model;

import com.zingme.online.users.model.Users;
import com.zingme.online.videos.model.Videos;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "upload_sessions")
@Getter
@Setter
public class UploadSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String uploadId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "videoId",
            nullable = false,
            unique = true
    )
    private Videos video;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId")
    private Users user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UploadSessionStatus status =
            UploadSessionStatus.UPLOADING;

    @Column(nullable = true)
    private String originalFilename;

    @Column(nullable = false)
    private Long fileSize = 0L;

    @Column(nullable = true)
    private Integer totalChunks = 0;

    @Column(nullable = true)
    private Integer uploadedChunks = 0;

    @Column(nullable = true)
    private String fileHash;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = true)
    private LocalDateTime lastActivityAt;
}
