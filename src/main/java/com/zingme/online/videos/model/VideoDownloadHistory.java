
package com.zingme.online.videos.model;

import com.zingme.online.users.model.Users;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "video_download_history")
@Getter
@Setter
public class VideoDownloadHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId")
    private Users user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "videoId")
    private Videos video;

    @Column(nullable = false)
    private String status = "success";

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime downloadedAt;

    @Column(nullable = true)
    private String errorMessage;
}
