package com.zingme.online.secretkey.repository;

import com.zingme.online.secretkey.model.SecretKey;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface SecretKeyRepository
        extends JpaRepository<SecretKey, String> {

    Optional<SecretKey> findByIdKey(String idKey);

    Optional<SecretKey> findFirstByActiveTrueOrderByCreatedAtDesc();

    @Modifying
    @Query("""
        UPDATE SecretKey s
        SET s.active = false
        WHERE s.active = true
    """)
    int deactivateAllActiveKeys();

    @Modifying
    @Query("""
        DELETE FROM SecretKey s
        WHERE s.active = false
        AND s.createdAt < :retentionDate
    """)
    int deleteOldInactiveKeys(
            @Param("retentionDate") Instant retentionDate
    );
}