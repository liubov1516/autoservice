package com.example.autoservice.common.event;

import java.time.Instant;
import java.util.UUID;

// Подія 1: замовлення створено. Спільний DTO для серіалізації між order-service і notification-service.
// eventId - унікальний ідентифікатор події, за ним споживач відсікає повторні доставки (ідемпотентність).
public record OrderCreatedEvent(UUID eventId,
                                Long orderId,
                                String clientName,
                                String carModel,
                                String plateNumber,
                                Instant occurredAt) {
}
