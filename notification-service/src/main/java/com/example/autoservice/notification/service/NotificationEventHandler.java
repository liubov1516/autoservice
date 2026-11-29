package com.example.autoservice.notification.service;

import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

// Уся логіка обробки подій. Ідемпотентна: брокер гарантує доставку "принаймні раз",
// тому та сама подія може прийти повторно - вдруге вона нічого не змінює.
// Повертає true, якщо подію оброблено, і false, якщо це дублікат.
@Service
public class NotificationEventHandler {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventHandler.class);

    private final NotificationRepository repository;

    public NotificationEventHandler(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean handleOrderCreated(OrderCreatedEvent event) {
        String message = "Замовлення #" + event.orderId() + " створено: клієнту " + event.clientName()
                + " надіслано лист-підтвердження (" + event.carModel() + ", " + event.plateNumber() + ")";
        return store(event.eventId(), event.orderId(), "ORDER_CREATED", message);
    }

    @Transactional
    public boolean handleOrderStatusChanged(OrderStatusChangedEvent event) {
        String message = "Замовлення #" + event.orderId() + ": статус змінено " + event.oldStatus()
                + " -> " + event.newStatus() + ", клієнта " + event.clientName() + " повідомлено";
        return store(event.eventId(), event.orderId(), "ORDER_STATUS_CHANGED", message);
    }

    @Transactional
    public boolean handleOrderDeleted(OrderDeletedEvent event) {
        String message = "Замовлення #" + event.orderId() + " видалено, клієнта " + event.clientName()
                + " повідомлено";
        return store(event.eventId(), event.orderId(), "ORDER_DELETED", message);
    }

    private boolean store(UUID eventId, Long orderId, String eventType, String message) {
        if (repository.existsByEventId(eventId)) {
            log.info("Подію {} вже оброблено, пропускаємо дублікат", eventId);
            return false;
        }
        repository.save(new Notification(eventId, orderId, eventType, message, LocalDateTime.now()));
        log.info("Оброблено подію {} ({}) для замовлення #{}", eventId, eventType, orderId);
        return true;
    }
}
