package com.zingme.online.messages_getway;

import com.corundumstudio.socketio.AckRequest;
import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIONamespace;
import com.corundumstudio.socketio.SocketIOServer;
import com.zingme.online.messages.service.MessageService;
import com.zingme.online.messages_getway.dto.DeleteMessageResult;
import com.zingme.online.messages_getway.dto.MessagesEventPayload;
import com.zingme.online.security.service.WsAuthService;
import com.zingme.online.security.dto.WsUserPrincipal;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import com.zingme.online.messages_getway.dto.MessagesEventPayload;
import com.zingme.online.messages.model.Messages;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class MessagesGateway {

    private final SocketIOServer server;
    private final WsAuthService wsAuthService;
    private final StringRedisTemplate redisTemplate;
    private final MessageService messageService;

    private static final long PRESENCE_TTL_SECONDS = 86400;

    private SocketIONamespace namespace;

    @PostConstruct
    public void initialize() {

        namespace = server.addNamespace("/messages");

        namespace.addConnectListener(this::handleConnection);
        namespace.addDisconnectListener(this::handleDisconnect);

        namespace.addEventListener(
                "chat_edit",
                MessagesEventPayload.ChatEdit.class,
                this::handleChatEdit
        );

        namespace.addEventListener(
                "chat_delete",
                MessagesEventPayload.ChatDelete.class,
                this::handleChatDelete
        );

        namespace.addEventListener(
                "messages:list_messages",
                MessagesEventPayload.ListMessages.class,
                this::handleListMessages
        );

        namespace.addEventListener(
                "messages:list_conversations",
                MessagesEventPayload.ListConversations.class,
                this::handleListConversations
        );

        namespace.addEventListener(
                "chat_typing",
                MessagesEventPayload.ChatTyping.class,
                this::handleTyping
        );
    }



    private void handleConnection(SocketIOClient client) {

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

            addOnlineSocket(
                    userId,
                    client.getSessionId().toString()
            );

            System.out.println(
                    "Messages socket authenticated: " + userId
            );

        } catch (Exception e) {

            System.err.println(
                    "Messages authentication failed: " + e.getMessage()
            );

            client.disconnect();
        }
    }



    private void handleDisconnect(SocketIOClient client) {

        String userId = client.get("userId");

        if (userId == null || userId.isBlank()) {
            return;
        }

        removeOnlineSocket(
                userId,
                client.getSessionId().toString()
        );

        System.out.println(
                "Messages socket disconnected: " + userId
        );
    }



    private String socketKey(String userId) {
        return "ws:online:" + userId;
    }

    private String presenceKey(String userId) {
        return "presence:" + userId;
    }

    private void addOnlineSocket(String userId, String socketId) {

        String socketKey = socketKey(userId);

        redisTemplate.opsForSet().add(socketKey, socketId);

        redisTemplate.expire(
                socketKey,
                Duration.ofSeconds(PRESENCE_TTL_SECONDS)
        );

        redisTemplate.opsForValue().set(
                presenceKey(userId),
                "1",
                Duration.ofSeconds(PRESENCE_TTL_SECONDS)
        );
    }

    private void removeOnlineSocket(String userId, String socketId) {

        String socketKey = socketKey(userId);

        redisTemplate.opsForSet().remove(socketKey, socketId);

        Long remaining = redisTemplate.opsForSet().size(socketKey);

        if (remaining == null || remaining == 0) {

            redisTemplate.delete(socketKey);

            redisTemplate.delete(presenceKey(userId));

        } else {

            redisTemplate.expire(
                    socketKey,
                    Duration.ofSeconds(PRESENCE_TTL_SECONDS)
            );
        }
    }

    public boolean checkOnline(String userId) {

        return Boolean.TRUE.equals(
                redisTemplate.hasKey(presenceKey(userId))
        );
    }



    public void emitToUser(
            String userId,
            String event,
            Object payload
    ) {

        namespace.getRoomOperations(userId)
                .sendEvent(event, payload);
    }

    public void sendChatMessage(
            String userId,
            Object message
    ) {

        emitToUser(
                userId,
                "chat_message",
                Map.of("message", message)
        );
    }

    public void emitBotTyping(
            String userId,
            String botId
    ) {

        emitToUser(
                userId,
                "bot_typing",
                Map.of(
                        "botId", botId,
                        "isTyping", true
                )
        );
    }

    public void emitBotStopTyping(
            String userId,
            String botId
    ) {

        emitToUser(
                userId,
                "bot_typing",
                Map.of(
                        "botId", botId,
                        "isTyping", false
                )
        );
    }
    private void handleChatEdit(
            SocketIOClient client,
            MessagesEventPayload.ChatEdit payload,
            AckRequest ackRequest
    ) {
        try {
            String userId = client.get("userId");
            String sessionId = client.get("sessionId");

            if (userId == null || userId.isBlank()) {
                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 401,
                        "message", "UNAUTHORIZED"
                ));
                return;
            }

            String messageId = payload.messageId();
            String newContent = payload.newContent();
            String iv = payload.iv();

            if (messageId == null || messageId.isBlank()
                    || newContent == null || newContent.isBlank()) {

                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 400,
                        "message", "INVALID_PAYLOAD"
                ));
                return;
            }

            Messages updatedMessage = messageService.editMessage(
                    messageId,
                    userId,
                    newContent,
                    sessionId,
                    iv
            );

            String receiverId = updatedMessage.getReceiver().getId();

            Map<String, Object> editPayload = Map.of(
                    "messageId", updatedMessage.getId(),
                    "newContent", updatedMessage.getContent(),
                    "isEdited", true,
                    "type", updatedMessage.getType(),
                    "mediaUrl", updatedMessage.getMediaUrl() == null
                            ? "" : updatedMessage.getMediaUrl()
            );

            emitToUser(receiverId, "chat_message_edited", editPayload);
            emitToUser(userId, "chat_message_edited", editPayload);

            ackRequest.sendAckData(Map.of(
                    "ok", true,
                    "statusCode", 200,
                    "data", updatedMessage
            ));

        } catch (Exception e) {

            ackRequest.sendAckData(Map.of(
                    "ok", false,
                    "statusCode", 500,
                    "message", e.getMessage() != null
                            ? e.getMessage() : "EDIT_FAILED"
            ));
        }
    }
    private void handleTyping(
            SocketIOClient client,
            MessagesEventPayload.ChatTyping payload,
            AckRequest ackRequest
    ) {
        String senderId = client.get("userId");

        if (senderId == null || senderId.isBlank()) {
            return;
        }

        String receiverId = payload.receiverId();

        if (receiverId == null || receiverId.isBlank()) {
            return;
        }

        namespace.getRoomOperations(receiverId)
                .sendEvent(
                        "chat_typing",
                        Map.of(
                                "senderId", senderId,
                                "isTyping", Boolean.TRUE.equals(payload.isTyping())
                        )
                );
    }
    private void handleChatDelete(
            SocketIOClient client,
            MessagesEventPayload.ChatDelete payload,
            AckRequest ackRequest
    ) {
        try {
            String userId = client.get("userId");

            if (userId == null || userId.isBlank()) {
                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 401,
                        "message", "UNAUTHORIZED"
                ));
                return;
            }

            String messageId = payload.messageId();

            if (messageId == null || messageId.isBlank()) {
                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 400,
                        "message", "MISSING_MESSAGE_ID"
                ));
                return;
            }

            boolean deleteForEveryone =
                    Boolean.TRUE.equals(payload.deleteForEveryone());

            Map<String, String> result = messageService.deleteMessage(
                    messageId,
                    userId,
                    deleteForEveryone
            );

            if (deleteForEveryone) {

                String receiverId = result.get("receiverId");

                Map<String, Object> deletePayload = Map.of(
                        "messageId", messageId
                );

                emitToUser(
                        receiverId,
                        "chat_message_deleted",
                        deletePayload
                );

                emitToUser(
                        userId,
                        "chat_message_deleted",
                        deletePayload
                );
            }

            ackRequest.sendAckData(Map.of(
                    "ok", true,
                    "statusCode", 200
            ));
            ackRequest.sendAckData(Map.of(
                    "ok", true,
                    "statusCode", 200
            ));

        } catch (Exception e) {

            ackRequest.sendAckData(Map.of(
                    "ok", false,
                    "statusCode", 500,
                    "message", e.getMessage() != null
                            ? e.getMessage() : "DEL_FAILED"
            ));
        }
    }


    private void handleListMessages(
            SocketIOClient client,
            MessagesEventPayload.ListMessages payload,
            AckRequest ackRequest
    ) {
        try {
            String senderId = client.get("userId");

            if (senderId == null || senderId.isBlank()) {
                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 401,
                        "message", "UNAUTHORIZED"
                ));
                return;
            }

            int page = payload.page() == null || payload.page() < 1
                    ? 1 : payload.page();

            int limit = payload.limit() == null || payload.limit() < 1
                    ? 10 : payload.limit();

            limit = Math.min(limit, 100);

            Map<String, Object> result = messageService.getChatList(
                    senderId,
                    page,
                    limit
            );

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("ok", true);
            response.put("statusCode", 200);
            response.put("items", result.get("data"));
            response.put("page", result.get("page"));
            response.put(
                    "hasMore",
                    (int) result.get("page") < (int) result.get("pageCount")
            );

            ackRequest.sendAckData(response);

        } catch (Exception e) {

            ackRequest.sendAckData(Map.of(
                    "ok", false,
                    "statusCode", 500,
                    "message", e.getMessage() != null
                            ? e.getMessage() : "FETCH_FAILED"
            ));
        }
    }
    private void handleListConversations(
            SocketIOClient client,
            MessagesEventPayload.ListConversations payload,
            AckRequest ackRequest
    ) {
        try {
            String senderId = client.get("userId");

            if (senderId == null || senderId.isBlank()) {
                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 401,
                        "message", "UNAUTHORIZED",
                        "code", "TOKEN_EXPIRED"
                ));
                return;
            }

            String receiverId = payload.userId();

            if (receiverId == null || receiverId.isBlank()) {
                ackRequest.sendAckData(Map.of(
                        "ok", false,
                        "statusCode", 400,
                        "message", "INVALID_PAYLOAD"
                ));
                return;
            }

            String cursor = payload.cursor();

            int limit = payload.limit() == null || payload.limit() < 1
                    ? 30 : payload.limit();

            limit = Math.min(limit, 100);

            var result = messageService.getConversationBetweenUsers(
                    senderId,
                    receiverId,
                    cursor,
                    limit,
                    senderId
            );

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("ok", true);
            response.put("statusCode", 200);
            response.put("conversations", result.get("data"));
            response.put("nextCursor", result.get("nextCursor"));
            response.put("hasMore", result.get("hasMore"));
            response.put("isBlocked", result.get("isBlocked"));

            ackRequest.sendAckData(response);

        } catch (Exception e) {

            ackRequest.sendAckData(Map.of(
                    "ok", false,
                    "statusCode", 500,
                    "message", e.getMessage() != null
                            ? e.getMessage() : "FETCH_FAILED"
            ));
        }
    }
}