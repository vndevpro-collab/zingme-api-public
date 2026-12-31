package com.zingme.online.notifications.repository;

import com.zingme.online.notifications.enums.NotificationType;
import com.zingme.online.notifications.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {

    Page<Notification> findByReceiver_IdAndTypeOrderByCreatedAtDesc(
            String receiverId,
            NotificationType type,
            Pageable pageable
    );
    Page<Notification> findByReceiver_IdAndTypeIsNullOrderByCreatedAtDesc(
            String receiverId,
            Pageable pageable
    );
    Page<Notification> findByReceiver_IdOrderByCreatedAtDesc(
            String receiverId,
            Pageable pageable
    );

}