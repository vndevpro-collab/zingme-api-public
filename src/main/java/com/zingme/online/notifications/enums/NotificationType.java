package com.zingme.online.notifications.enums;

public enum NotificationType {

    FRIEND_REQUEST("friend_request"),
    FRIEND_ACCEPTED("friend_accepted"),

    POST_LIKE("post_like"),
    POST_COMMENT("post_comment"),
    COMMENT_REPLY("comment_reply"),

    FOLLOW("follow"),

    MESSAGE("message"),

    MESSAGE_REQUEST("message_request"),
    MESSAGE_REQUEST_ACCEPTED("message_request_accepted"),
    REQUEST_REMOVE_DEVICE("request_remove_device"),
    MESSAGE_RECEIVED("message_received"),

    LIVESTREAM_START("livestream_start"),
    ACCEPT_JOIN_GROUP("accept_join_group"),
    REJECT_JOIN_GROUP("reject_join_group"),
    SYSTEM_ALERT("system_alert");

    private final String value;

    NotificationType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}