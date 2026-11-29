package com.example.autoservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Сторона публікатора (producer): оголошує лише обмінник (exchange).
// Черги й прив'язки оголошує споживач - producer не знає, хто на події підписаний.
@Configuration
public class MessagingConfig {

    public static final String EXCHANGE = "autoservice.events";

    // Контракт повідомлень (ті самі ключі використовує notification-service)
    public static final String ROUTING_ORDER_CREATED = "order.created";
    public static final String ROUTING_ORDER_STATUS_CHANGED = "order.status-changed";
    public static final String ROUTING_ORDER_DELETED = "order.deleted";

    // durable = true: обмінник переживає перезапуск брокера
    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // Події йдуть як JSON; Spring Boot автоматично підхоплює цей бін для RabbitTemplate
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTrustedPackages("com.example.autoservice.common.event");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
