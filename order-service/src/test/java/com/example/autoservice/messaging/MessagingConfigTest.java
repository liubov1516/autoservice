package com.example.autoservice.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.TopicExchange;

import static org.assertj.core.api.Assertions.assertThat;

class MessagingConfigTest {

    @Test
    void exchangeIsDurableTopicSoItSurvivesBrokerRestart() {
        TopicExchange exchange = new MessagingConfig().eventsExchange();

        assertThat(exchange.getName()).isEqualTo("autoservice.events");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(exchange.isAutoDelete()).isFalse();
    }

    @Test
    void routingKeysMatchTheContractUsedByConsumer() {
        assertThat(MessagingConfig.ROUTING_ORDER_CREATED).isEqualTo("order.created");
        assertThat(MessagingConfig.ROUTING_ORDER_STATUS_CHANGED).isEqualTo("order.status-changed");
        assertThat(MessagingConfig.ROUTING_ORDER_DELETED).isEqualTo("order.deleted");
    }
}
