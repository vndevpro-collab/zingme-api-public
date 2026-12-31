
package com.zingme.online.users.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "other_info",
        indexes = {
                @Index(
                        name = "idx_other_info_userId",
                        columnList = "userId"
                )
        }
)
@Getter
@Setter
public class UserOtherInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "type", nullable = false, length = 255)
    private String type;

    @Column(name = "platform", nullable = true)
    private String platform;

    @Column(name = "url", columnDefinition = "TEXT", nullable = true)
    private String url;

    @Column(name = "company", columnDefinition = "TEXT", nullable = true)
    private String company;

    @Column(name = "position", columnDefinition = "TEXT", nullable = true)
    private String position;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId")
    private Users user;
}
