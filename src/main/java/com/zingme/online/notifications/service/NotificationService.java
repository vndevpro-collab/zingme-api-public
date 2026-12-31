package com.zingme.online.notifications.service;

import com.zingme.online.notifications.enums.NotificationType;
import com.zingme.online.notifications.model.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
import  com.zingme.online.notifications.repository.NotificationRepository;
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public Page<Notification> getNotifications(
            String userId,
            NotificationType type,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        if (type == null) {
            return notificationRepository
                    .findByReceiver_IdOrderByCreatedAtDesc(
                            userId,
                            pageable
                    );
        }

        return notificationRepository
                .findByReceiver_IdAndTypeOrderByCreatedAtDesc(
                        userId,
                        type,
                        pageable
                );
    }
}