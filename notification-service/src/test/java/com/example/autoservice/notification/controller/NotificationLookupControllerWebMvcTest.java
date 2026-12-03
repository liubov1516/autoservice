package com.example.autoservice.notification.controller;

import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.service.NotificationQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationLookupController.class)
class NotificationLookupControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationQueryService queries;

    @Test
    void countReturnsNumberOfNotifications() throws Exception {
        when(queries.count(5L)).thenReturn(3L);

        mockMvc.perform(get("/api/notifications/orders/5/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(5))
                .andExpect(jsonPath("$.count").value(3));
    }

    @Test
    void latestReturnsNotification() throws Exception {
        when(queries.latest(5L)).thenReturn(Optional.of(sample(5L, "ORDER_CREATED")));

        mockMvc.perform(get("/api/notifications/orders/5/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(5))
                .andExpect(jsonPath("$.eventType").value("ORDER_CREATED"));
    }

    @Test
    void latestReturns404WhenNothingFound() throws Exception {
        when(queries.latest(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/notifications/orders/99/latest"))
                .andExpect(status().isNotFound());
    }

    @Test
    void historyReturnsListAndEmptyListWhenNothingFound() throws Exception {
        when(queries.history(5L)).thenReturn(List.of(sample(5L, "ORDER_CREATED"), sample(5L, "ORDER_DELETED")));
        when(queries.history(99L)).thenReturn(List.of());

        mockMvc.perform(get("/api/notifications/orders/5/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].eventType").value("ORDER_DELETED"));
        mockMvc.perform(get("/api/notifications/orders/99/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    private static Notification sample(Long orderId, String type) {
        return new Notification(UUID.randomUUID(), orderId, type, "Замовлення #" + orderId,
                LocalDateTime.of(2026, 11, 1, 12, 0));
    }
}
