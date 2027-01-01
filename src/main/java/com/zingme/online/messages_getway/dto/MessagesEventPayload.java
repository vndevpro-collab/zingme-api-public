package com.zingme.online.messages_getway.dto;

public class MessagesEventPayload {

    public record ChatEdit(
            String messageId,
            String newContent,
            String iv
    ) {}

    public record ChatDelete(
            String messageId,
            Boolean deleteForEveryone
    ) {}

    public record ListMessages(
            Integer page,
            Integer limit
    ) {}

    public record ListConversations(
            String userId,
            String cursor,
            Integer limit
    ) {}

    public record ChatTyping(
            String receiverId,
            Boolean isTyping
    ) {}
}