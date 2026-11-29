package com.example.autoservice.messaging;

import com.example.autoservice.common.event.OrderDeletedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitOrderEventSenderTest {

    private final OrderDeletedEvent event = new OrderDeletedEvent(UUID.randomUUID(), 1L, "Іван", Instant.now());

    @Test
    void sendPublishesEventToExchangeWithRoutingKey() {
        // Arrange
        RabbitTemplate template = mock(RabbitTemplate.class);
        RabbitOrderEventSender sender = new RabbitOrderEventSender(template);

        // Act
        sender.send("order.deleted", event);

        // Assert
        verify(template).convertAndSend(MessagingConfig.EXCHANGE, "order.deleted", (Object) event);
    }

    @Test
    void sendDoesNotFailBusinessActionWhenBrokerIsUnreachable() {
        // Arrange: брокер недоступний
        RabbitTemplate template = mock(RabbitTemplate.class);
        doThrow(new AmqpConnectException(new IOException("брокер недоступний")))
                .when(template).convertAndSend(anyString(), anyString(), any(Object.class));
        RabbitOrderEventSender sender = new RabbitOrderEventSender(template);

        // Act + Assert: бізнес-дію вже зафіксовано, тому виняток не піднімається
        assertThatCode(() -> sender.send("order.deleted", event)).doesNotThrowAnyException();
    }
}
