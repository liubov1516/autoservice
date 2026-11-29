package com.example.autoservice.common.event;

import com.example.autoservice.common.dto.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Події передаються через брокер як JSON, тому перевіряємо, що вони без втрат
// серіалізуються й десеріалізуються (саме так працюють обидва сервіси).
class EventSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final Instant now = Instant.parse("2026-11-01T12:00:00Z");

    @Test
    void orderCreatedEventSurvivesJsonRoundTrip() throws Exception {
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), 7L, "Іван Петренко",
                "Skoda Octavia", "AA1234BB", now);

        String json = mapper.writeValueAsString(event);

        assertThat(mapper.readValue(json, OrderCreatedEvent.class)).isEqualTo(event);
    }

    @Test
    void orderStatusChangedEventSurvivesJsonRoundTrip() throws Exception {
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(UUID.randomUUID(), 7L, "Іван Петренко",
                OrderStatus.NEW, OrderStatus.DONE, now);

        String json = mapper.writeValueAsString(event);

        assertThat(mapper.readValue(json, OrderStatusChangedEvent.class)).isEqualTo(event);
    }

    @Test
    void orderDeletedEventSurvivesJsonRoundTrip() throws Exception {
        OrderDeletedEvent event = new OrderDeletedEvent(UUID.randomUUID(), 7L, "Іван Петренко", now);

        String json = mapper.writeValueAsString(event);

        assertThat(mapper.readValue(json, OrderDeletedEvent.class)).isEqualTo(event);
    }
}
