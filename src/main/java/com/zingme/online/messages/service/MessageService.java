package com.zingme.online.messages.service;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;

import com.zingme.online.blocks.service.BlocksService;
import com.zingme.online.common.UsersHelperService;
import com.zingme.online.conversation.model.Conversation;
import com.zingme.online.conversation.service.ConversationService;
import com.zingme.online.friends.service.FriendsService;
import com.zingme.online.messages.dto.MessageCursor;
import com.zingme.online.messages.model.Messages;
import com.zingme.online.messages.repository.MessageRepository;
import com.zingme.online.notification_gateways.service.NotificationGetawayService;
import com.zingme.online.session.service.SessionService;
import com.zingme.online.users.model.Users;
import com.zingme.online.users.repository.UsersRepository;
import com.zingme.online.users.service.UsersService;
import lombok.AllArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;
import java.time.Duration;

import org.springframework.data.domain.PageRequest;


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
public class MessageService  {
    private final MessageRepository messageRepository;
    private final UsersRepository usersRepository;
    private final MessageRateLimitService messageRateLimitService;
    private final MessageEncryptionService encryptionService;    private final ClientEncryptionService clientEncryptionService;
    private final UsersHelperService usersHelperService;
    private final CaptchaService captchaService;
    private final FriendsService friendsService;
    private final StringRedisTemplate redisTemplate;
    private final ConversationService conversationService;
    private final SessionService sessionService;
    private final MessageAntiSpamService  messageAntiSpamService;
    private final NotificationGetawayService notificationGatewayService;
    private final BlocksService blocksService;
    private final ObjectMapper objectMapper;



    public Messages sendMessage(
            String senderId,
            String receiverId,
            String sessionId,
            String content,
            String iv,
            String type,
            String mediaUrl,
            String captchaToken,
            String replyToId,
            boolean isForwarded,
            String idMessageForwarded
    ) {
        if (iv == null || iv.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Missing iv"
            );
        }

        var session = sessionService.getSessionBySessionId(sessionId);

        if (session == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Session expired"
            );
        }

        if (session.aesKey() == null || session.aesKey().isBlank()) {
            sessionService.revokeSession(senderId, sessionId);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Missing chat encryption key"
            );
        }

        // 2. Giải mã nội dung từ client
        String decryptedContent = clientEncryptionService.decryptClientPayload(
                content,
                iv,
                session.aesKey()
        );

        String sanitizedContent = decryptedContent == null
                ? ""
                : decryptedContent.trim();

        if (sanitizedContent.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Tin nhắn quá dài"
            );
        }

        String dedupeKey = messageDedupeKey(
                senderId, receiverId, content, type, mediaUrl
        );

        String inflightValue = "inflight:" + UUID.randomUUID();
        Duration dedupeTtl = Duration.ofMillis(1200);

        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                dedupeKey,
                inflightValue,
                dedupeTtl
        );

        if (!Boolean.TRUE.equals(acquired)) {

            for (int i = 0; i < 6; i++) {
                String value = redisTemplate.opsForValue().get(dedupeKey);

                if (value != null && !value.startsWith("inflight:")) {
                    Messages existing = findMessageWithUsers(value);

                    if (existing != null) {
                        return existing;
                    }

                    break;
                }

                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted while checking duplicate", e);
                }
            }

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Duplicate message detected"
            );
        }

        try {
            Users sender = usersHelperService.findUserEntityById(senderId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Người gửi không tồn tại"
                    ));

            Users receiver = usersHelperService.findUserEntityById(receiverId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Người nhận không tồn tại"
                    ));

            boolean isBlocked = blocksService.isBlocked(senderId, receiverId);
            boolean isFriend = friendsService.isFriend(senderId, receiverId);

            Messages forwardedMsg = null;

            if (isForwarded) {
                forwardedMsg = messageRepository
                        .findForwardMessageById(idMessageForwarded)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Tin nhắn không tồn tại để chuyển tiếp"
                        ));
            }

            if (sender == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Người gửi không tồn tại"
                );
            }

            if (receiver == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Người nhận không tồn tại"
                );
            }

            if (isBlocked) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Không thể gửi tin nhắn. Bạn hoặc người này đã chặn đối phương"
                );
            }

            boolean hasSentBefore =
                    messageRepository.existsBySender_IdAndReceiver_Id(
                            senderId, receiverId
                    );

            boolean hasReceiverReplied =
                    messageRepository.existsBySender_IdAndReceiver_Id(
                            receiverId, senderId
                    );

            if (!isFriend && !receiver.getIsBot()) {
                if (hasSentBefore && !hasReceiverReplied) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Bạn chỉ có thể gửi 1 tin nhắn khi người này chưa phản hồi, hoặc hãy trở thành bạn bè để tiếp tục gửi tin nhắn"
                    );
                }
            }

            if (senderId.equals(receiverId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Không thể gửi tin nhắn cho chính bản thân"
                );
            }

            if ("image".equals(type) || mediaUrl != null) {
                boolean isImageSpam =
                        messageRateLimitService.checkImageSpam(senderId);

                if (isImageSpam) {
                    messageAntiSpamService.markRequireCaptcha(senderId);
                }
            }

            boolean isSpam = messageRateLimitService
                    .checkConversationSpam(senderId, receiverId);

            if (isSpam) {
                messageAntiSpamService.markRequireCaptcha(senderId);
            }

            boolean needCaptcha =
                    messageAntiSpamService.requireCaptcha(senderId);

            if (needCaptcha) {
                if (captchaToken == null || captchaToken.isBlank()) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN, "NEED_CAPTCHA"
                    );
                }

                boolean captchaValid = captchaService.verify(captchaToken);

                if (!captchaValid) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN, "INVALID_CAPTCHA"
                    );
                }

                messageAntiSpamService.clearCaptcha(senderId);
            }

            if (!sanitizedContent.isEmpty()) {
                boolean isDuplicate = messageRateLimitService
                        .checkDuplicate(senderId, sanitizedContent);

                if (isDuplicate) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Nghi vấn spam, vui lòng thử lại"
                    );
                }
            }

            String encryptedContent = sanitizedContent.isEmpty()
                    ? null
                    : encryptionService.encrypt(sanitizedContent);

            if (Boolean.FALSE.equals(receiver.getVerified())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Tài khoản của người nhận chưa được xác thực hoặc đã bị khóa, nên không thể nhận tin nhắn"
                );
            }

            Conversation conversation =
                    conversationService.getOrCreatePrivateConversation(
                            senderId, receiverId
                    );

            if (replyToId != null && !replyToId.isBlank()) {
                Messages replyToMessage = messageRepository
                        .findById(replyToId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Tin nhắn gốc không tồn tại"
                        ));
            }

            Users originalSenderInfo = null;

            if (isForwarded) {
                if (forwardedMsg == null) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Tin nhắn không tồn tại để chuyển tiếp"
                    );
                }

                if (Boolean.TRUE.equals(forwardedMsg.getIsRecalled())) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Tin nhắn đã bị thu hồi, không thể chuyển tiếp"
                    );
                }

                boolean isDuplicate = messageRateLimitService
                        .checkDuplicate(senderId, sanitizedContent);

                if (isDuplicate) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Nghi vấn spam chuyển tiếp tin nhắn, vui lòng thử lại"
                    );
                }

                originalSenderInfo = forwardedMsg.getSender();
            }

            // 14. Tạo message entity
            Messages message = new Messages();

            message.setConversation(conversation);
            message.setSender(sender);
            message.setReceiver(receiver);
            message.setType(type);
            message.setMediaUrl(mediaUrl);
            message.setContent(encryptedContent);
            message.setReplyToId(replyToId);
            message.setIsForwarded(isForwarded);
            message.setIsRead(false);
            message.setForwardFromUser(originalSenderInfo);

            Messages savedMessage = messageRepository.save(message);

            redisTemplate.opsForValue().set(
                    dedupeKey,
                    savedMessage.getId(),
                    dedupeTtl
            );

            Messages result = findMessageWithUsers(savedMessage.getId());

//            if (receiver.getIsBot()) {
//                aiQueueService.generateAiReply(
//                        savedMessage.getId(),
//                        senderId,
//                        receiver.getId(),
//                        sanitizedContent
//                );
//
//                return result;
//            }

            String notificationMessage =
                    sender.getFullname() + ": " + sanitizedContent;

            notificationGatewayService.notifySendMessage(
                    sender.getId(),
                    sanitizedContent
            );

            notificationGatewayService.notifyReceiveMessage(
                    receiver.getId(),
                    notificationMessage
            );

            return result;

        } catch (RuntimeException e) {

            String currentValue = redisTemplate.opsForValue().get(dedupeKey);

            if (inflightValue.equals(currentValue)) {
                redisTemplate.delete(dedupeKey);
            }

            throw e;
        }
    }
    public Messages editMessage(
            String messageId,
            String userId,
            String newContent,
            String sessionId,
            String iv
    ) {
        var session = sessionService.getSessionBySessionId(sessionId);

        if (session == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Session expired"
            );
        }

        if (session.aesKey() == null || session.aesKey().isBlank()) {
            sessionService.revokeSession(userId, sessionId);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Missing chat encryption key"
            );
        }

        String decryptedContent = clientEncryptionService.decryptClientPayload(
                newContent,
                iv,
                session.aesKey()
        );

        String sanitizedContent = decryptedContent == null
                ? ""
                : decryptedContent.trim();

        Messages message = messageRepository
                .findMessageWithUsers(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tin nhắn không tồn tại"
                ));

        if (!userId.equals(message.getSender().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền sửa tin nhắn này"
            );
        }

        if (Boolean.TRUE.equals(message.getIsRecalled())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không thể sửa tin nhắn đã thu hồi"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        long timeElapsed = Duration.between(
                message.getCreatedAt(),
                now
        ).toMillis();

        long editLimit = Duration.ofHours(1).toMillis();

        if (timeElapsed > editLimit) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vì lý do bảo vệ người dùng cả 2 phía, để tránh gian lận, chúng tôi hạn chế thời gian sửa trong vòng 1 giờ"
            );
        }

        String encryptedContent = encryptionService.encrypt(sanitizedContent);

        message.setContent(encryptedContent);
        message.setIsEdited(true);


        return messageRepository.save(message);
    }
    public Map<String, String> deleteMessage(
            String messageId,
            String userId,
            boolean deleteForEveryone
    ) {
        Messages message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Tin nhắn không tồn tại"
                ));

        if (deleteForEveryone) {

            if (!message.getSender().getId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Không có quyền"
                );
            }

            long elapsed = Duration.between(
                    message.getCreatedAt(),
                    LocalDateTime.now()
            ).toMillis();

            if (elapsed > 24 * 60 * 60 * 1000L) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Đã quá 24h, không thể thu hồi tin nhắn này"
                );
            }

            message.setIsRecalled(true);
            message.setContent("Tin nhắn đã được thu hồi");
            message.setMediaUrl(null);
            message.setType("text");

            messageRepository.save(message);
            String receiverId = message.getReceiver().getId();

            return Map.of(
                    "type", "RECALL",
                    "messageId", messageId,
                    "receiverId", receiverId
            );
        }

        List<String> deletedBy = message.getDeletedBy();

        if (deletedBy == null) {
            deletedBy = new ArrayList<>();
        }

        if (!deletedBy.contains(userId)) {
            deletedBy.add(userId);
            message.setDeletedBy(deletedBy);
            messageRepository.save(message);
        }
        String receiverId = message.getReceiver().getId();

        return Map.of(
                "type", "DELETE_FOR_ME",
                "messageId", messageId,
                "receiverId", receiverId
        );
    }
    private String messageDedupeKey(
            String senderId,
            String receiverId,
            String content,
            String type,
            String mediaUrl
    ) {
        String raw = String.join("|",
                senderId,
                receiverId,
                content == null ? "" : content,
                type == null ? "" : type,
                mediaUrl == null ? "" : mediaUrl
        );

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));

            return "message:dedupe:" +
                    HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private Messages findMessageWithUsers(String messageId) {
        return messageRepository.findMessageWithUsers(messageId)
                .orElse(null);
    }

    private String encodeMessageCursor(
            LocalDateTime createdAt,
            String id
    ) {
        try {
            Map<String, Object> cursor = Map.of(
                    "createdAt", createdAt.toString(),
                    "id", id
            );

            byte[] json = objectMapper.writeValueAsBytes(cursor);

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(json);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Cannot encode message cursor", e
            );
        }
    }

    private MessageCursor decodeMessageCursor(String cursor) {
        try {
            byte[] decoded = Base64.getUrlDecoder()
                    .decode(cursor);

            JsonNode node = objectMapper.readTree(decoded);

            String createdAt = node.get("createdAt").asText();
            String id = node.get("id").asText();

            if (createdAt.isBlank() || id.isBlank()) {
                throw new IllegalArgumentException("Invalid cursor");
            }

            return new MessageCursor(
                    LocalDateTime.parse(createdAt),
                    id
            );

        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid message cursor"
            );
        }
    }

    @Transactional
    public Map<String, Object> getConversationBetweenUsers(
            String userAId,
            String userBId,
            String cursor,
            int limit,
            String currentUserId
    ) {
        int safeLimit = Math.min(
                Math.max(limit, 1),
                100
        );

        if (!currentUserId.equals(userAId)
                && !currentUserId.equals(userBId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền xem hội thoại này"
            );
        }

        boolean isAExists = usersRepository.existsById(userAId);
        boolean isBExists = usersRepository.existsById(userBId);

        boolean isBlocked = blocksService.isBlocked(
                userAId,
                userBId
        );

        if (!isAExists || !isBExists) {
            return Map.of(
                    "data", List.of(),
                    "nextCursor", "",
                    "hasMore", false,
                    "isBlocked", isBlocked
            );
        }

        LocalDateTime cursorCreatedAt = null;
        String cursorId = null;

        if (cursor != null && !cursor.isBlank()) {
            MessageCursor decoded = decodeMessageCursor(cursor);

            cursorCreatedAt = decoded.createdAt();
            cursorId = decoded.id();
        }

        String currentUserJson;

        try {
            currentUserJson = objectMapper.writeValueAsString(currentUserId);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }

        List<Messages> messages =
                messageRepository.findConversationMessages(
                        userAId,
                        userBId,
                        currentUserJson,
                        cursorCreatedAt,
                        cursorId,
                        PageRequest.of(0, safeLimit + 1)
                );

        boolean isAOnline = checkOnline(userAId);
        boolean isBOnline = checkOnline(userBId);

        boolean hasMore = messages.size() > safeLimit;

        if (hasMore) {
            messages.remove(messages.size() - 1);
        }

        String nextCursor = null;

        if (hasMore && !messages.isEmpty()) {
            Messages lastMessage = messages.get(messages.size() - 1);

            nextCursor = encodeMessageCursor(
                    lastMessage.getCreatedAt(),
                    lastMessage.getId()
            );
        }

        List<String> messageIdsToMarkAsRead = messages.stream()
                .filter(message ->
                        currentUserId.equals(message.getReceiver().getId())
                                && !Boolean.TRUE.equals(message.getIsRead())
                )
                .map(Messages::getId)
                .toList();

        if (!messageIdsToMarkAsRead.isEmpty()) {
            messageRepository.markMessagesAsRead(
                    messageIdsToMarkAsRead,
                    currentUserId
            );

            // Update in-memory objects as well
            messages.stream()
                    .filter(message ->
                            messageIdsToMarkAsRead.contains(message.getId())
                    )
                    .forEach(message -> message.setIsRead(true));
        }

        List<Map<String, Object>> data = messages.stream()
                .map(msg -> {
                    Users sender = msg.getSender();
                    Users receiver = msg.getReceiver();

                    Map<String, Object> senderData = new LinkedHashMap<>();

                    senderData.put("id", sender.getId());
                    senderData.put("username", sender.getUsername());
                    senderData.put("fullname", sender.getFullname());
                    senderData.put("avatar", sender.getAvatar());
                    senderData.put(
                            "online",
                            sender.getId().equals(userAId)
                                    ? isAOnline
                                    : isBOnline
                    );
                    senderData.put("isBot", sender.getIsBot());

                    Map<String, Object> receiverData = new LinkedHashMap<>();

                    receiverData.put("id", receiver.getId());
                    receiverData.put("username", receiver.getUsername());
                    receiverData.put("fullname", receiver.getFullname());
                    receiverData.put("avatar", receiver.getAvatar());
                    receiverData.put(
                            "online",
                            receiver.getId().equals(userAId)
                                    ? isAOnline
                                    : isBOnline
                    );
                    receiverData.put("isBot", receiver.getIsBot());

                    // Reply
                    Map<String, Object> replyData = null;

                    if (msg.getReplyTo() != null) {
                        Messages reply = msg.getReplyTo();

                        Map<String, Object> replySenderData = null;

                        if (reply.getSender() != null) {
                            replySenderData = new LinkedHashMap<>();

                            replySenderData.put(
                                    "id",
                                    reply.getSender().getId()
                            );
                            replySenderData.put(
                                    "fullname",
                                    reply.getSender().getFullname()
                            );
                            replySenderData.put(
                                    "isBot",
                                    reply.getSender().getIsBot()
                            );
                        }

                        replyData = new LinkedHashMap<>();

                        replyData.put("id", reply.getId());
                        replyData.put(
                                "content",
                                reply.getContent() == null
                                        ? null
                                        : encryptionService.decrypt(reply.getContent())
                        );
                        replyData.put("type", reply.getType());
                        replyData.put("sender", replySenderData);
                    }

                    Map<String, Object> forwardData = null;

                    if (msg.getForwardFromUser() != null) {
                        Users forwardUser = msg.getForwardFromUser();

                        boolean forwardOnline =
                                forwardUser.getId().equals(userAId)
                                        ? isAOnline
                                        : forwardUser.getId().equals(userBId)
                                        && isBOnline;

                        forwardData = new LinkedHashMap<>();

                        forwardData.put("id", forwardUser.getId());
                        forwardData.put("fullname", forwardUser.getFullname());
                        forwardData.put("avatar", forwardUser.getAvatar());
                        forwardData.put("username", forwardUser.getUsername());
                        forwardData.put("online", forwardOnline);
                        forwardData.put("isBot", forwardUser.getIsBot());
                    }

                    // Message
                    Map<String, Object> result = new LinkedHashMap<>();

                    result.put("id", msg.getId());

                    result.put(
                            "content",
                            msg.getContent() == null
                                    ? null
                                    : encryptionService.decrypt(msg.getContent())
                    );

                    result.put("createdAt", msg.getCreatedAt());
                    result.put("isRead", msg.getIsRead());
                    result.put("type", msg.getType());
                    result.put("isRecalled", msg.getIsRecalled());
                    result.put("deletedBy", msg.getDeletedBy());
                    result.put("mediaUrl", msg.getMediaUrl());
                    result.put("isForwarded", msg.getIsForwarded());

                    result.put("sender", senderData);
                    result.put("receiver", receiverData);
                    result.put("replyTo", replyData);
                    result.put("forwardFromUser", forwardData);

                    return result;
                })
                .toList();

        // 11. Return
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("data", data);
        response.put("nextCursor", nextCursor);
        response.put("hasMore", hasMore);
        response.put("isBlocked", isBlocked);

        return response;
    }
    private boolean checkOnline(String userId) {
        Boolean exists = redisTemplate.hasKey("presence:" + userId);
        return Boolean.TRUE.equals(exists);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getChatList(
            String senderId,
            int page,
            int limit
    ) {
        int safePage = Math.max(page, 1);
        int safeLimit = Math.max(limit, 1);

        List<Messages> allMessages =
                messageRepository.findChatListMessages(senderId);

        Set<String> otherUserIds = new HashSet<>();

        for (Messages message : allMessages) {
            String otherUserId = message.getSender().getId().equals(senderId)
                    ? message.getReceiver().getId()
                    : message.getSender().getId();

            otherUserIds.add(otherUserId);
        }

        Map<String, Boolean> onlineStatusMap = new HashMap<>();

        for (String otherUserId : otherUserIds) {
            Boolean isOnline = redisTemplate.hasKey(
                    "presence:" + otherUserId
            );

            onlineStatusMap.put(
                    otherUserId,
                    Boolean.TRUE.equals(isOnline)
            );
        }

        Map<String, Map<String, Object>> conversationMap =
                new LinkedHashMap<>();

        for (Messages message : allMessages) {

            Users sender = message.getSender();
            Users receiver = message.getReceiver();

            boolean isCurrentUserSender =
                    sender.getId().equals(senderId);

            Users otherUser = isCurrentUserSender
                    ? receiver
                    : sender;

            String otherUserId = otherUser.getId();

            boolean isOtherUserOnline =
                    onlineStatusMap.getOrDefault(otherUserId, false);

            // First message with this user
            if (!conversationMap.containsKey(otherUserId)) {

                // Other user data
                Map<String, Object> userData = new LinkedHashMap<>();

                userData.put("id", otherUser.getId());
                userData.put("username", otherUser.getUsername());
                userData.put("fullname", otherUser.getFullname());
                userData.put("avatar", otherUser.getAvatar());
                userData.put("online", isOtherUserOnline);
                userData.put("isBot", otherUser.getIsBot());

                // Sender data
                Map<String, Object> senderData = new LinkedHashMap<>();

                senderData.put("id", sender.getId());
                senderData.put("username", sender.getUsername());
                senderData.put("fullname", sender.getFullname());
                senderData.put("avatar", sender.getAvatar());

                senderData.put(
                        "online",
                        sender.getId().equals(senderId)
                                || onlineStatusMap.getOrDefault(
                                sender.getId(),
                                false
                        )
                );

                senderData.put("isBot", sender.getIsBot());

                Map<String, Object> receiverData = new LinkedHashMap<>();

                receiverData.put("id", receiver.getId());
                receiverData.put("username", receiver.getUsername());
                receiverData.put("fullname", receiver.getFullname());
                receiverData.put("avatar", receiver.getAvatar());

                receiverData.put(
                        "online",
                        receiver.getId().equals(senderId)
                                || onlineStatusMap.getOrDefault(
                                receiver.getId(),
                                false
                        )
                );

                receiverData.put("isBot", receiver.getIsBot());

                // Last message
                Map<String, Object> lastMessage = new LinkedHashMap<>();

                lastMessage.put("id", message.getId());

                lastMessage.put(
                        "content",
                        message.getContent() == null
                                ? null
                                : encryptionService.decrypt(
                                message.getContent()
                        )
                );

                lastMessage.put("type", message.getType());
                lastMessage.put("mediaUrl", message.getMediaUrl());
                lastMessage.put("createdAt", message.getCreatedAt());
                lastMessage.put("isRead", message.getIsRead());
                lastMessage.put("sender", senderData);
                lastMessage.put("receiver", receiverData);

                // Conversation
                Map<String, Object> conversation = new LinkedHashMap<>();

                conversation.put("id", otherUserId);
                conversation.put("user", userData);
                conversation.put("lastMessage", lastMessage);

                conversation.put(
                        "unreadCount",
                        !Boolean.TRUE.equals(message.getIsRead())
                                && !isCurrentUserSender
                                ? 1
                                : 0
                );

                conversationMap.put(otherUserId, conversation);

            } else if (
                    !Boolean.TRUE.equals(message.getIsRead())
                            && !isCurrentUserSender
            ) {

                Map<String, Object> existing =
                        conversationMap.get(otherUserId);

                int unreadCount = ((Number) existing.get("unreadCount"))
                        .intValue();

                existing.put("unreadCount", unreadCount + 1);
            }
        }

        List<Map<String, Object>> allConversations =
                new ArrayList<>(conversationMap.values());

        int total = allConversations.size();

        int startIndex = (int) Math.min(
                (long) (safePage - 1) * safeLimit,
                total
        );

        int endIndex = Math.min(
                startIndex + safeLimit,
                total
        );

        List<Map<String, Object>> paginatedConversations =
                new ArrayList<>(
                        allConversations.subList(startIndex, endIndex)
                );

        // 8. Response
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("data", paginatedConversations);
        response.put("total", total);
        response.put("page", safePage);
        response.put("limit", safeLimit);
        response.put(
                "pageCount",
                (int) Math.ceil((double) total / safeLimit)
        );

        return response;
    }
}
