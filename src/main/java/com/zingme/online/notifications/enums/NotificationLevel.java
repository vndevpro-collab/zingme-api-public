package com.zingme.online.notifications.enums;

public enum NotificationLevel {

    INFO("info"),
    WARNING("warning"),
    ALERT("alert");

    private final String value;

    NotificationLevel(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}