package com.zingme.online.users.model;

import com.zingme.online.users.model.Users;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "user_devices",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_user_devices_user_deviceHash",
                        columnNames = {"userId", "deviceHash"}
                )
        }
)
@Getter
@Setter
public class UserDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "deviceId", nullable = false, length = 255)
    private String deviceId;

    @Column(name = "sessionId", length = 255)
    private String sessionId;

    @Column(name = "deviceType", length = 255)
    private String deviceType;

    @Column(name = "operateNetwork", length = 255)
    private String operateNetwork;

    @Column(length = 255)
    private String country;

    @Column(length = 255)
    private String city;

    @Column(name = "deviceModel")
    private String deviceModel;

    @Column(name = "deviceHash")
    private String deviceHash;

    @Column(name = "deviceBrand")
    private String deviceBrand;

    @Column(name = "firstSeen")
    private Instant firstSeen;

    @Column(name = "lastSeen")
    private Instant lastSeen;

    @Column(name = "isTrusted")
    private Boolean isTrusted;

    @Column(name = "osVersion", length = 255)
    private String osVersion;

    @Column(name = "ipAddress", nullable = false, length = 255)
    private String ipAddress;

    @CreationTimestamp
    @Column(name = "eventTime", nullable = false, updatable = false)
    private Instant eventTime;

    @Column(name = "userAgent", length = 255)
    private String userAgent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId", nullable = false)
    private Users user;
}