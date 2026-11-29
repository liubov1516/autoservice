package com.example.autoservice.messaging;

import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Публікує події в брокер лише після успішної транзакції (AFTER_COMMIT).
// Якщо бізнес-дія завершилась помилкою або транзакцію відкочено - ці методи не викликаються
// і жодна подія в брокер не потрапляє.
@Component
public class OrderEventPublisher {

    private final OrderEventSender sender;

    public OrderEventPublisher(OrderEventSender sender) {
        this.sender = sender;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCreated(OrderCreatedEvent event) {
        sender.send(MessagingConfig.ROUTING_ORDER_CREATED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        sender.send(MessagingConfig.ROUTING_ORDER_STATUS_CHANGED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderDeleted(OrderDeletedEvent event) {
        sender.send(MessagingConfig.ROUTING_ORDER_DELETED, event);
    }
}
