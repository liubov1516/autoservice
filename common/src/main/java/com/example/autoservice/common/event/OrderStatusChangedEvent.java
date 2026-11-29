package com.example.autoservice.common.event;

import com.example.autoservice.common.dto.OrderStatus;

import java.time.Instant;
import java.util.UUID;

// Подія 2: статус замовлення змінився (наприклад, NEW -> DONE)
public record OrderStatusChangedEvent(UUID eventId,
                                      Long orderId,
                                      String clientName,
                                      OrderStatus oldStatus,
                                      OrderStatus newStatus,
                                      Instant occurredAt) {
}
