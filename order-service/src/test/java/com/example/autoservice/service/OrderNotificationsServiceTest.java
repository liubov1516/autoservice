package com.example.autoservice.service;

import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import com.example.autoservice.integration.port.LatestNotificationLookup;
import com.example.autoservice.integration.port.NotificationCountLookup;
import com.example.autoservice.integration.port.NotificationHistoryLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Сервіс працює лише з портами - тут вони замінені заглушками, мережі немає.
class OrderNotificationsServiceTest {

    private RepairOrderService orders;
    private NotificationCountLookup counts;
    private LatestNotificationLookup latest;
    private NotificationHistoryLookup history;
    private OrderNotificationsService service;

    @BeforeEach
    void setUp() {
        orders = mock(RepairOrderService.class);
        counts = mock(NotificationCountLookup.class);
        latest = mock(LatestNotificationLookup.class);
        history = mock(NotificationHistoryLookup.class);
        service = new OrderNotificationsService(orders, counts, latest, history);
    }

    @Test
    void countDelegatesToPort() {
        when(counts.countForOrder(5)).thenReturn(3L);

        assertThat(service.count(5L)).isEqualTo(3);
    }

    @Test
    void latestDelegatesToPort() {
        NotificationInfo info = new NotificationInfo(1L, 5L, "ORDER_CREATED", "текст", LocalDateTime.now());
        when(latest.latestForOrder(5)).thenReturn(info);

        assertThat(service.latest(5L)).isSameAs(info);
    }

    @Test
    void historyDelegatesToPort() {
        NotificationInfo info = new NotificationInfo(1L, 5L, "ORDER_CREATED", "текст", LocalDateTime.now());
        when(history.historyForOrder(5)).thenReturn(List.of(info));

        assertThat(service.history(5L)).containsExactly(info);
    }

    @Test
    void unknownOrderIsRejectedBeforeAskingNotificationService() {
        when(orders.findById(99L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> service.count(99L)).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(counts, latest, history);
    }

    @Test
    void portFailuresArePropagatedAsOurOwnException() {
        when(counts.countForOrder(5)).thenThrow(new NotificationServiceUnavailableException("недоступний"));

        assertThatThrownBy(() -> service.count(5L)).isInstanceOf(NotificationServiceUnavailableException.class);
    }
}
