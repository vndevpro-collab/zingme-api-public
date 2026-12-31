package com.zingme.online.notification_gateways.service;

import com.zingme.online.notification_gateways.config.RabbitMQConfig;
import com.zingme.online.notification_gateways.dto.NotificationJob;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationGetawayService {

    private final RabbitTemplate rabbitTemplate;

    private void addJob(String type, Map<String, Object> payload) {
        NotificationJob job = new NotificationJob(type, payload);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                job
        );
    }

    public void notifyMoveGroup(
            String userId,
            String oldGroupName,
            String newGroupName
    ) {
        String message = "Bạn đã được Admin dời từ nhóm cũ: "
                + oldGroupName + " sang nhóm mới: " + newGroupName;

        addJob("moveGroup", Map.of(
                "userId", userId,
                "message", message
        ));
    }

    public void notifyAddGroup(
            String[] userIds,
            String groupName
    ) {
        String message = "You have been added to group: " + groupName;

        addJob("addGroup", Map.of(
                "userIds", userIds,
                "message", message
        ));
    }

    public void notifyDeleteGroup(String userId, String groupName) {
        String message = "Bạn đã bị xóa khỏi nhóm: " + groupName;

        addJob("deleteGroup", Map.of(
                "userId", userId,
                "message", message
        ));
    }

    public void notifyLoginSuccess(
            String userId,
            String username,
            String ipAddress,
            String userAgent
    ) {
        String time = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
        );

        String message = "Phát hiện phiên đăng nhập mới với tài khoản: "
                + username
                + " vào lúc " + time
                + ", IP: " + ipAddress
                + ", User-Agent: " + userAgent;

        addJob("loginSuccess", Map.of(
                "userId", userId,
                "message", message
        ));
    }

    public void notifyLoginFail(String userId, String username) {
        String message = "Đăng nhập thất bại với tài khoản: " + username;

        addJob("loginFail", Map.of(
                "userId", userId,
                "message", message
        ));
    }

    public void notifyReceiveMessage(String userId, String message) {
        addJob("receiveMessage", Map.of(
                "userId", userId,
                "type", "MESSAGE_RECEIVED",
                "level", "INFO",
                "message", message
        ));
    }

    public void notifySendMessage(String id, String sanitizedContent) {
        addJob("sendMessage", Map.of(
                "id", id,
                "sanitizedContent", sanitizedContent,
                "type", "MESSAGE_SENT",
                "level", "INFO",
                "message", sanitizedContent
        ));

    }

    public void sendFriendRequestNotification(String receiverId, String id, String fullname, String username) {
        addJob("sendFriendRequestNotification", Map.of(
                receiverId,
                id,
                fullname,
                username

        ));
    }

    public void addFriendRequestNotification(String senderId, String receiverId, String fullname) {

    }
}