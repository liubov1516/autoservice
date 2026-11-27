package com.example.autoservice.notification.controller;

import com.example.autoservice.notification.async.OrderNotificationOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.CompletableFuture;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// У цьому сервісі немає Spring Security, тому додаткових налаштувань не потрібно
@WebMvcTest(NotificationController.class)
class NotificationControllerWebMvcTest {

    private static final String ORDER_JSON = """
            {
              "id": 1,
              "clientName": "Іван Петренко",
              "carModel": "Skoda Octavia",
              "plateNumber": "AA1234BB",
              "status": "NEW"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderNotificationOrchestrator orchestrator;

    @Test
    void successfulNotificationReturnsOkWithCombinedResult() throws Exception {
        // Arrange
        when(orchestrator.notifyAboutNewOrder(any()))
                .thenReturn(CompletableFuture.completedFuture("лист надіслано | рахунок згенеровано"));

        // Act + Assert
        mockMvc.perform(post("/api/notifications/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ORDER_JSON))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("надіслано")));
    }

    @Test
    void rejectedExecutorReturnsServiceUnavailableInsteadOfRandom500() throws Exception {
        // Arrange: виконавець переповнений - кидає TaskRejectedException прямо під час виклику
        when(orchestrator.notifyAboutNewOrder(any())).thenThrow(new TaskRejectedException("переповнено"));

        // Act + Assert: зрозуміла відповідь 503, а не випадкова 500
        mockMvc.perform(post("/api/notifications/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ORDER_JSON))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("пізніше")));
    }
}
