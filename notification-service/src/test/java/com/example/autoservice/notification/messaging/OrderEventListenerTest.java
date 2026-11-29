package com.example.autoservice.notification.messaging;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import com.example.autoservice.notification.service.NotificationEventHandler;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

// Слухач тонкий: кожне повідомлення просто передається відповідному методу обробника
class OrderEventListenerTest {

    private final NotificationEventHandler handler = mock(NotificationEventHandler.class);
    private final OrderEventListener listener = new OrderEventListener(handler);

    @Test
    void createdMessageIsPassedToHandler() {
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), 1L, "Іван", "Skoda", "AA1234BB", Instant.now());

        listener.onOrderCreated(event);

        verify(handler).handleOrderCreated(event);
    }

    @Test
    void statusChangedMessageIsPassedToHandler() {
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(UUID.randomUUID(), 1L, "Іван",
                OrderStatus.NEW, OrderStatus.DONE, Instant.now());

        listener.onOrderStatusChanged(event);

        verify(handler).handleOrderStatusChanged(event);
    }

    @Test
    void deletedMessageIsPassedToHandler() {
        OrderDeletedEvent event = new OrderDeletedEvent(UUID.randomUUID(), 1L, "Іван", Instant.now());

        listener.onOrderDeleted(event);

        verify(handler).handleOrderDeleted(event);
    }
}
