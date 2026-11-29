package com.example.autoservice.notification.messaging;

import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import com.example.autoservice.notification.service.NotificationEventHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

// Тонкий слухач: бере повідомлення з черги й передає обробнику, власної логіки немає
@Component
public class OrderEventListener {

    private final NotificationEventHandler handler;

    public OrderEventListener(NotificationEventHandler handler) {
        this.handler = handler;
    }

    @RabbitListener(queues = MessagingConfig.QUEUE_ORDER_CREATED)
    public void onOrderCreated(OrderCreatedEvent event) {
        handler.handleOrderCreated(event);
    }

    @RabbitListener(queues = MessagingConfig.QUEUE_ORDER_STATUS_CHANGED)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        handler.handleOrderStatusChanged(event);
    }

    @RabbitListener(queues = MessagingConfig.QUEUE_ORDER_DELETED)
    public void onOrderDeleted(OrderDeletedEvent event) {
        handler.handleOrderDeleted(event);
    }
}
