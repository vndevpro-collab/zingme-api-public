package com.zingme.online.notification_gateways.consumer;

import com.zingme.online.notification_gateways.config.RabbitMQConfig;
import com.zingme.online.notification_gateways.dto.NotificationJob;
import com.zingme.online.notification_gateways.getaway.NotificationsGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationsGateway gateway;

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void handleSendNotification(NotificationJob job) {

        String type = job.type();
        Map<String, Object> payload = job.payload();

        switch (type) {

            case "moveGroup" ->
                    gateway.sendMoveGroupNotification(
                            (String) payload.get("userId"),
                            (String) payload.get("message")
                    );

            case "deleteGroup", "deleteSubGroup" ->
                    gateway.sendDeleteNotificationGroup(
                            (String) payload.get("userId"),
                            (String) payload.get("message")
                    );

            case "loginSuccess" ->
                    gateway.sendLoginSuccessNotification(
                            (String) payload.get("userId"),
                            (String) payload.get("message")
                    );

            case "loginFail" ->
                    gateway.sendLoginFailNotification(
                            (String) payload.get("userId"),
                            (String) payload.get("message")
                    );

            default ->
                    System.out.println("Unknown notification type: " + type);
        }
    }
}