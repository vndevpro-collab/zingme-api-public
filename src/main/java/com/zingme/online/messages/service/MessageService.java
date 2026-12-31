package com.zingme.online.messages.service;

import com.zingme.online.blocks.service.BlocksService;
import com.zingme.online.common.UsersHelperService;
import com.zingme.online.conversation.model.Conversation;
import com.zingme.online.conversation.service.ConversationService;
import com.zingme.online.friends.service.FriendsService;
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
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

import java.time.Duration;

@Service
@AllArgsConstructor
public class MessageService  {
    private final MessageRepository messageRepository;
    private final UsersRepository usersRepository;
    private final MessageRateLimitService messageRateLimitService;
    private final EncryptionService encryptionService;
    private final ClientEncryptionService clientEncryptionService;
    private final UsersHelperService usersHelperService;
    private final CaptchaService captchaService;
    private final FriendsService friendsService;
    private final StringRedisTemplate redisTemplate;
    private final ConversationService conversationService;
    private final SessionService sessionService;
    private final MessageAntiSpamService  messageAntiSpamService;
    private final NotificationGetawayService notificationGatewayService;
    private final BlocksService blocksService;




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
}
