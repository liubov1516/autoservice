package com.example.autoservice.integration;

import java.time.LocalDateTime;

// Власна модель сервісу A: не залежить від того, як дані прийшли (REST JSON чи protobuf).
public record NotificationInfo(Long id, Long orderId, String eventType, String message, LocalDateTime createdAt) {
}
