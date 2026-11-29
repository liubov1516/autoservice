package com.example.autoservice.messaging;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Кожна з трьох подій іде у свій ключ маршрутизації
class OrderEventPublisherTest {

    private final RecordingOrderEventSender sender = new RecordingOrderEventSender();
    private final OrderEventPublisher publisher = new OrderEventPublisher(sender);

    @Test
    void orderCreatedGoesToOrderCreatedRoutingKey() {
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), 1L, "Іван", "Skoda", "AA1234BB", Instant.now());

        publisher.onOrderCreated(event);

        assertThat(sender.sent).hasSize(1);
        assertThat(sender.sent.get(0).routingKey()).isEqualTo("order.created");
        assertThat(sender.sent.get(0).event()).isSameAs(event);
    }

    @Test
    void orderStatusChangedGoesToStatusChangedRoutingKey() {
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(UUID.randomUUID(), 1L, "Іван",
                OrderStatus.NEW, OrderStatus.DONE, Instant.now());

        publisher.onOrderStatusChanged(event);

        assertThat(sender.sent).hasSize(1);
        assertThat(sender.sent.get(0).routingKey()).isEqualTo("order.status-changed");
    }

    @Test
    void orderDeletedGoesToDeletedRoutingKey() {
        OrderDeletedEvent event = new OrderDeletedEvent(UUID.randomUUID(), 1L, "Іван", Instant.now());

        publisher.onOrderDeleted(event);

        assertThat(sender.sent).hasSize(1);
        assertThat(sender.sent.get(0).routingKey()).isEqualTo("order.deleted");
    }
}
