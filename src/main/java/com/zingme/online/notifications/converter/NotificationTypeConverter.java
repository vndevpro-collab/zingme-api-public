package com.zingme.online.notifications.converter;

import com.zingme.online.notifications.enums.NotificationType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class NotificationTypeConverter
        implements AttributeConverter<NotificationType, String> {

    @Override
    public String convertToDatabaseColumn(NotificationType attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public NotificationType convertToEntityAttribute(String value) {
        if (value == null) {
            return null;
        }

        for (NotificationType type : NotificationType.values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }

        throw new IllegalArgumentException(
                "Unknown NotificationType: " + value
        );
    }
}