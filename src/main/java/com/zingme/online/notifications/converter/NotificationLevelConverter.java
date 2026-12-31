package com.zingme.online.notifications.converter;

import com.zingme.online.notifications.enums.NotificationLevel;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class NotificationLevelConverter
        implements AttributeConverter<NotificationLevel, String> {

    @Override
    public String convertToDatabaseColumn(NotificationLevel attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public NotificationLevel convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }

        for (NotificationLevel level : NotificationLevel.values()) {
            if (level.getValue().equals(value)) {
                return level;
            }
        }

        throw new IllegalArgumentException(
                "Unknown NotificationLevel: " + value
        );
    }
}