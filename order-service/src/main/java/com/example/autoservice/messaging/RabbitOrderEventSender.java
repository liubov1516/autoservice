package com.example.autoservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

// Справжня відправка в RabbitMQ. Повідомлення за замовчуванням persistent (зберігаються на диску брокера).
@Component
public class RabbitOrderEventSender implements OrderEventSender {

    private static final Logger log = LoggerFactory.getLogger(RabbitOrderEventSender.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitOrderEventSender(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void send(String routingKey, Object event) {
        try {
            rabbitTemplate.convertAndSend(MessagingConfig.EXCHANGE, routingKey, event);
            log.info("Подію {} опубліковано в брокер", routingKey);
        } catch (AmqpException e) {
            // Бізнес-дію вже зафіксовано в БД, тому клієнту відповідаємо успіхом, а збій брокера лише логуємо.
            // Обмеження: якщо брокер недоступний саме зараз, ця подія втрачається.
            // Надійне рішення - патерн transactional outbox (подія спершу пишеться в БД в тій самій транзакції).
            log.error("Не вдалося опублікувати подію {}: {}", routingKey, e.getMessage());
        }
    }
}
