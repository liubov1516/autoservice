package com.example.autoservice.notification.controller;

import com.example.autoservice.notification.entity.Notification;

import java.time.LocalDateTime;
import java.util.UUID;

// Відповідь API: те, що бачить клієнт (сутність назовні не віддаємо)
public record NotificationResponse(Long id,
                                   UUID eventId,
                                   Long orderId,
                                   String eventType,
                                   String message,
                                   LocalDateTime createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getEventId(),
                notification.getOrderId(), notification.getEventType(), notification.getMessage(),
                notification.getCreatedAt());
    }
}
