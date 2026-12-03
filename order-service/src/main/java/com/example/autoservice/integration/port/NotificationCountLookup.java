package com.example.autoservice.integration.port;

// Порт №1: скільки сповіщень отримав клієнт по замовленню (дані належать notification-service).
public interface NotificationCountLookup {

    long countForOrder(long orderId);
}
