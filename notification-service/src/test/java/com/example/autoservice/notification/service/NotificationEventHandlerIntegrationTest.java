package com.example.autoservice.notification.service;

import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Те саме, але з справжнім репозиторієм на вбудованій H2 (не Postgres): перевіряємо
// ідемпотентність разом із UNIQUE-обмеженням у таблиці.
@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import(NotificationEventHandler.class)
class NotificationEventHandlerIntegrationTest {

    @Autowired
    private NotificationEventHandler handler;

    @Autowired
    private NotificationRepository repository;

    @Test
    void sameEventDeliveredTwiceLeavesExactlyOneRecord() {
        // Arrange
        OrderCreatedEvent event = new OrderCreatedEvent(UUID.randomUUID(), 5L, "Іван", "Skoda",
                "AA1234BB", Instant.now());

        // Act
        boolean first = handler.handleOrderCreated(event);
        boolean second = handler.handleOrderCreated(event);

        // Assert: результат такий самий, як після першої обробки
        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void differentEventsAreStoredSeparately() {
        OrderCreatedEvent first = new OrderCreatedEvent(UUID.randomUUID(), 5L, "Іван", "Skoda", "AA1234BB", Instant.now());
        OrderCreatedEvent second = new OrderCreatedEvent(UUID.randomUUID(), 6L, "Марія", "Audi", "BB1111CC", Instant.now());

        handler.handleOrderCreated(first);
        handler.handleOrderCreated(second);

        assertThat(repository.count()).isEqualTo(2);
        assertThat(repository.findAllByOrderByIdDesc()).extracting(Notification::getOrderId)
                .containsExactly(6L, 5L);
    }

    @Test
    void databaseItselfRejectsSecondRecordWithSameEventId() {
        // Страховка на випадок гонки: навіть якщо перевірку обійдено, UNIQUE не пропустить дубль
        UUID eventId = UUID.randomUUID();
        repository.saveAndFlush(new Notification(eventId, 1L, "ORDER_CREATED", "перше", LocalDateTime.now()));

        assertThatThrownBy(() ->
                repository.saveAndFlush(new Notification(eventId, 1L, "ORDER_CREATED", "друге", LocalDateTime.now())))
                .isInstanceOf(Exception.class);
    }
}
