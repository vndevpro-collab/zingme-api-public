package com.zingme.online.notification_gateways.getaway;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;

import com.zingme.online.security.dto.WsUserPrincipal;
import com.zingme.online.security.service.WsAuthService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.time.Duration;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class NotificationsGateway {

    private final SocketIOServer server;
    private final WsAuthService wsAuthService;
    private final StringRedisTemplate redisTemplate;

    private static final long PRESENCE_TTL_SECONDS = 120;

    private String presenceKey(String userId) {
        return "user_ws_online:" + userId;
    }

    @PostConstruct
    public void start() {

        server.addConnectListener(client -> {

            try {
                String cookieHeader = client.getHandshakeData()
                        .getHttpHeaders()
                        .get("Cookie");

                WsUserPrincipal principal =
                        wsAuthService.authenticate(cookieHeader);

                String userId = principal.userId();
                String sessionId = principal.sessionId();

                client.set("userId", userId);
                client.set("sessionId", sessionId);

                client.joinRoom(userId);

                setOnlinePresence(userId, client.getSessionId().toString());

                System.out.println("Socket authenticated: " + userId);

            } catch (Exception e) {

                System.err.println("Socket authentication failed: " + e.getMessage());

                client.disconnect();
            }
        });

        server.addDisconnectListener(client -> {

            String userId = client.get("userId");

            if (userId != null) {
                clearOnlinePresence(
                        userId,
                        client.getSessionId().toString()
                );
            }

            System.out.println(
                    "Client disconnected: " + client.getSessionId()
            );
        });

        server.start();
    }

    private void setOnlinePresence(String userId, String socketId) {

        redisTemplate.opsForValue().set(
                presenceKey(userId),
                socketId,
                Duration.ofSeconds(PRESENCE_TTL_SECONDS)
        );
    }

    private void clearOnlinePresence(String userId, String socketId) {

        String key = presenceKey(userId);

        String currentSocketId = redisTemplate.opsForValue().get(key);

        if (socketId.equals(currentSocketId)) {
            redisTemplate.delete(key);
        }
    }

    public void emitToUser(
            String userId,
            String event,
            Object payload
    ) {
        server.getRoomOperations(userId)
                .sendEvent(event, payload);
    }

    public void sendLoginSuccessNotification(
            String userId,
            String message
    ) {
        emitToUser(
                userId,
                "login-success",
                Map.of("message", message)
        );
    }

    public void sendLoginFailNotification(
            String userId,
            String message
    ) {
        emitToUser(
                userId,
                "login-fail",
                Map.of("message", message)
        );
    }

    public void sendMoveGroupNotification(
            String userId,
            String message
    ) {
        emitToUser(
                userId,
                "move-group",
                Map.of("message", message)
        );
    }

    public void sendDeleteNotificationGroup(
            String userId,
            String message
    ) {
        emitToUser(
                userId,
                "delete-from-group",
                Map.of("message", message)
        );
    }

    @PreDestroy
    public void stop() {
        server.stop();
    }
}