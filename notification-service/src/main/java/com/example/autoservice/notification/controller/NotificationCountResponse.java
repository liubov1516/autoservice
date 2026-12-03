package com.example.autoservice.notification.controller;

// Відповідь REST: кількість сповіщень по замовленню
public record NotificationCountResponse(Long orderId, long count) {
}
