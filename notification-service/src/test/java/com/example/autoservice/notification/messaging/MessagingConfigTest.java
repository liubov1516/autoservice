package com.example.autoservice.notification.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Перевіряємо топологію брокера без самого брокера: черги durable, є черга мертвих листів,
// кожна подія має власну прив'язку - саме це гарантує, що дані не губляться
class MessagingConfigTest {

    private final MessagingConfig config = new MessagingConfig();

    @Test
    void queuesAreDurableAndDeadLetteredSoNoMessageIsLost() {
        List<Queue> queues = List.of(config.orderCreatedQueue(), config.orderStatusChangedQueue(),
                config.orderDeletedQueue());

        for (Queue queue : queues) {
            assertThat(queue.isDurable()).isTrue();
            assertThat(queue.getArguments())
                    .containsEntry("x-dead-letter-exchange", MessagingConfig.DEAD_LETTER_EXCHANGE)
                    .containsEntry("x-dead-letter-routing-key", MessagingConfig.DEAD_LETTER_ROUTING_KEY);
        }
        assertThat(config.deadLetterQueue().isDurable()).isTrue();
    }

    @Test
    void eachEventTypeIsBoundToItsOwnQueueByRoutingKey() {
        assertBinding(config.orderCreatedBinding(), "order.created", "notification.order-created");
        assertBinding(config.orderStatusChangedBinding(), "order.status-changed", "notification.order-status-changed");
        assertBinding(config.orderDeletedBinding(), "order.deleted", "notification.order-deleted");
    }

    @Test
    void exchangeIsDurableTopicWithTheSameNameAsProducerUses() {
        assertThat(config.eventsExchange().getName()).isEqualTo("autoservice.events");
        assertThat(config.eventsExchange().isDurable()).isTrue();
    }

    private void assertBinding(Binding binding, String routingKey, String queueName) {
        assertThat(binding.getExchange()).isEqualTo("autoservice.events");
        assertThat(binding.getRoutingKey()).isEqualTo(routingKey);
        assertThat(binding.getDestination()).isEqualTo(queueName);
    }
}
