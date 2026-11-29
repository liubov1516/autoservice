package com.example.autoservice.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Сторона споживача (consumer): оголошує свої черги й прив'язує їх до обмінника.
// Усі черги durable: якщо споживач зупинений, повідомлення чекають у черзі й не втрачаються.
@Configuration
public class MessagingConfig {

    public static final String EXCHANGE = "autoservice.events";
    public static final String DEAD_LETTER_EXCHANGE = "autoservice.events.dlx";
    public static final String DEAD_LETTER_ROUTING_KEY = "dead";

    // Контракт повідомлень (ті самі ключі публікує order-service)
    public static final String ROUTING_ORDER_CREATED = "order.created";
    public static final String ROUTING_ORDER_STATUS_CHANGED = "order.status-changed";
    public static final String ROUTING_ORDER_DELETED = "order.deleted";

    public static final String QUEUE_ORDER_CREATED = "notification.order-created";
    public static final String QUEUE_ORDER_STATUS_CHANGED = "notification.order-status-changed";
    public static final String QUEUE_ORDER_DELETED = "notification.order-deleted";
    public static final String DEAD_LETTER_QUEUE = "notification.dead-letter";

    // Обмінник оголошується і тут, і в producer (оголошення ідемпотентне), щоб порядок запуску був неважливий
    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // черги мертвих листів: сюди потрапляють повідомлення, які не вдалося обробити

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with(DEAD_LETTER_ROUTING_KEY);
    }

    //  по одній черзі на кожну бізнес-подію

    @Bean
    public Queue orderCreatedQueue() {
        return durableQueueWithDeadLetter(QUEUE_ORDER_CREATED);
    }

    @Bean
    public Binding orderCreatedBinding() {
        return BindingBuilder.bind(orderCreatedQueue()).to(eventsExchange()).with(ROUTING_ORDER_CREATED);
    }

    @Bean
    public Queue orderStatusChangedQueue() {
        return durableQueueWithDeadLetter(QUEUE_ORDER_STATUS_CHANGED);
    }

    @Bean
    public Binding orderStatusChangedBinding() {
        return BindingBuilder.bind(orderStatusChangedQueue()).to(eventsExchange())
                .with(ROUTING_ORDER_STATUS_CHANGED);
    }

    @Bean
    public Queue orderDeletedQueue() {
        return durableQueueWithDeadLetter(QUEUE_ORDER_DELETED);
    }

    @Bean
    public Binding orderDeletedBinding() {
        return BindingBuilder.bind(orderDeletedQueue()).to(eventsExchange()).with(ROUTING_ORDER_DELETED);
    }

    // Повідомлення в JSON; Spring Boot автоматично підхоплює цей бін для слухачів
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("com.example.autoservice.common.event");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    private Queue durableQueueWithDeadLetter(String name) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }
}
