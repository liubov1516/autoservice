package com.example.autoservice.common.event;

import java.time.Instant;
import java.util.UUID;

// Подія 3: замовлення видалено
public record OrderDeletedEvent(UUID eventId,
                                Long orderId,
                                String clientName,
                                Instant occurredAt) {
}
