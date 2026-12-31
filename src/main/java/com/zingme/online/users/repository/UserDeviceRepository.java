package com.zingme.online.users.repository;


import com.zingme.online.users.model.UserDevice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserDeviceRepository extends JpaRepository<UserDevice, String> {
    Optional<UserDevice> findByUser_IdAndDeviceHash(
            String userId,
            String deviceHash
    );
    Optional<UserDevice> findByUser_IdAndDeviceId(
            String userId,
            String deviceId
    );

    boolean existsByUser_IdAndDeviceHash(
            String userId,
            String deviceHash
    );
}