package com.example.autoservice.notification.controller;

import com.example.autoservice.notification.entity.Notification;
import com.example.autoservice.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Результат обробки подій видно через GET /api/notifications
@WebMvcTest(StoredNotificationController.class)
class StoredNotificationControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationRepository repository;

    @Test
    void listReturnsStoredNotifications() throws Exception {
        // Arrange
        Notification notification = new Notification(UUID.randomUUID(), 5L, "ORDER_CREATED",
                "Замовлення #5 створено", LocalDateTime.of(2026, 11, 1, 12, 0));
        when(repository.findAllByOrderByIdDesc()).thenReturn(List.of(notification));

        // Act + Assert
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(5))
                .andExpect(jsonPath("$[0].eventType").value("ORDER_CREATED"));
    }

    @Test
    void listReturnsEmptyArrayWhenNothingStored() throws Exception {
        when(repository.findAllByOrderByIdDesc()).thenReturn(List.of());

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
