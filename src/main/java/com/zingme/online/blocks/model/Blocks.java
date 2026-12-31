package com.zingme.online.blocks.model;

import com.zingme.online.users.model.Users;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "blocks",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UQ_blocks_blockerId_blockedId",
                        columnNames = {"blockerId", "blockedId"}
                )
        },
        indexes = {
                @Index(name = "IDX_blocks_blockerId", columnList = "blockerId"),
                @Index(name = "IDX_blocks_blockedId", columnList = "blockedId")
        }
)
@Getter
@Setter
public class Blocks {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "blockerId", nullable = false)
    private String blockerId;

    @Column(name = "blockedId", nullable = false)
    private String blockedId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "blockerId",
            insertable = false,
            updatable = false
    )
    private Users blocker;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "blockedId",
            insertable = false,
            updatable = false
    )
    private Users blocked;

    @CreationTimestamp
    @Column(name = "createdAt", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}