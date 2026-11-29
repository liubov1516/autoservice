package com.example.autoservice.notification.service;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Unit-тести обробника подій (Сценарій 5): без Spring і без бази, репозиторій - мок.
@ExtendWith(MockitoExtension.class)
class NotificationEventHandlerTest {

    @Mock
    private NotificationRepository repository;

    @InjectMocks
    private NotificationEventHandler handler;

    // ---------- перша обробка: результат зберігається ----------

    @Test
    void handleOrderCreatedStoresNotificationForNewEvent() {
        // Arrange
        UUID eventId = UUID.randomUUID();
        OrderCreatedEvent event = new OrderCreatedEvent(eventId, 5L, "Іван Петренко", "Skoda Octavia",
                "AA1234BB", Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(false);

        // Act
        boolean processed = handler.handleOrderCreated(event);

        // Assert
        assertThat(processed).isTrue();
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getEventId()).isEqualTo(eventId);
        assertThat(saved.getOrderId()).isEqualTo(5L);
        assertThat(saved.getEventType()).isEqualTo("ORDER_CREATED");
        assertThat(saved.getMessage()).contains("#5").contains("Іван Петренко");
    }

    @Test
    void handleOrderStatusChangedStoresNotificationWithBothStatuses() {
        // Arrange
        UUID eventId = UUID.randomUUID();
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(eventId, 6L, "Марія", OrderStatus.NEW,
                OrderStatus.DONE, Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(false);

        // Act
        boolean processed = handler.handleOrderStatusChanged(event);

        // Assert
        assertThat(processed).isTrue();
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("ORDER_STATUS_CHANGED");
        assertThat(captor.getValue().getMessage()).contains("NEW").contains("DONE");
    }

    @Test
    void handleOrderDeletedStoresNotification() {
        // Arrange
        UUID eventId = UUID.randomUUID();
        OrderDeletedEvent event = new OrderDeletedEvent(eventId, 7L, "Олег", Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(false);

        // Act
        boolean processed = handler.handleOrderDeleted(event);

        // Assert
        assertThat(processed).isTrue();
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("ORDER_DELETED");
    }

    // ---------- повторна доставка тієї самої події: нічого не змінюється ----------

    @Test
    void sameOrderCreatedEventDeliveredTwiceIsProcessedOnlyOnce() {
        // Arrange: перший раз події немає в БД, другий - вона вже є
        UUID eventId = UUID.randomUUID();
        OrderCreatedEvent event = new OrderCreatedEvent(eventId, 5L, "Іван", "Skoda", "AA1234BB", Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(false, true);

        // Act
        boolean first = handler.handleOrderCreated(event);
        boolean second = handler.handleOrderCreated(event);

        // Assert: друга доставка - дублікат, збереження відбулось лише раз
        assertThat(first).isTrue();
        assertThat(second).isFalse();
        verify(repository, times(1)).save(any(Notification.class));
    }

    @Test
    void sameStatusChangedEventDeliveredTwiceIsProcessedOnlyOnce() {
        UUID eventId = UUID.randomUUID();
        OrderStatusChangedEvent event = new OrderStatusChangedEvent(eventId, 6L, "Марія", OrderStatus.NEW,
                OrderStatus.DONE, Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(false, true);

        boolean first = handler.handleOrderStatusChanged(event);
        boolean second = handler.handleOrderStatusChanged(event);

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        verify(repository, times(1)).save(any(Notification.class));
    }

    @Test
    void sameOrderDeletedEventDeliveredTwiceIsProcessedOnlyOnce() {
        UUID eventId = UUID.randomUUID();
        OrderDeletedEvent event = new OrderDeletedEvent(eventId, 7L, "Олег", Instant.now());
        when(repository.existsByEventId(eventId)).thenReturn(false, true);

        boolean first = handler.handleOrderDeleted(event);
        boolean second = handler.handleOrderDeleted(event);

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        verify(repository, times(1)).save(any(Notification.class));
    }
}
