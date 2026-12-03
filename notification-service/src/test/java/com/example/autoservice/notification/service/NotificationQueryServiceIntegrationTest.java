package com.example.autoservice.notification.service;

import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import(NotificationQueryService.class)
class NotificationQueryServiceIntegrationTest {

    @Autowired
    private NotificationQueryService service;

    @Autowired
    private NotificationRepository repository;

    @BeforeEach
    void setUp() {
        repository.save(notification(5L, "ORDER_CREATED", "перше"));
        repository.save(notification(5L, "ORDER_STATUS_CHANGED", "друге"));
        repository.save(notification(6L, "ORDER_CREATED", "чуже"));
    }

    @Test
    void countsOnlyNotificationsOfRequestedOrder() {
        assertThat(service.count(5L)).isEqualTo(2);
        assertThat(service.count(6L)).isEqualTo(1);
        assertThat(service.count(99L)).isZero();
    }

    @Test
    void latestReturnsNewestNotificationOfOrder() {
        assertThat(service.latest(5L)).isPresent()
                .get().extracting(Notification::getMessage).isEqualTo("друге");
    }

    @Test
    void latestIsEmptyWhenOrderHasNoNotifications() {
        assertThat(service.latest(99L)).isEmpty();
    }

    @Test
    void historyIsOrderedFromOldestToNewest() {
        assertThat(service.history(5L)).extracting(Notification::getMessage)
                .containsExactly("перше", "друге");
        assertThat(service.history(99L)).isEmpty();
    }

    private static Notification notification(Long orderId, String type, String message) {
        return new Notification(UUID.randomUUID(), orderId, type, message, LocalDateTime.of(2026, 11, 1, 12, 0));
    }
}
