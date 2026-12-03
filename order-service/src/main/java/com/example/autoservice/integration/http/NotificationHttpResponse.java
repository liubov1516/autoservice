package com.example.autoservice.integration.http;

import java.time.LocalDateTime;

// Форма JSON, яку віддає notification-service. Зайві поля (eventId тощо) ігноруються.
public record NotificationHttpResponse(Long id, Long orderId, String eventType, String message,
                                       LocalDateTime createdAt) {
}
