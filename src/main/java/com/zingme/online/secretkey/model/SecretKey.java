package com.zingme.online.secretkey.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "secret_keys")
@Getter
@Setter
public class SecretKey {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String secretKey;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String privateKey;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String publicKey;

    @Column(columnDefinition = "TEXT", nullable = true)
    private String idKey;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "isActive", nullable = false)
    private boolean active = false;

    @Column(nullable = false)
    @UpdateTimestamp
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }
    }


}