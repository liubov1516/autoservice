package com.example.autoservice.controller;

import com.example.autoservice.integration.NotificationInfo;
import com.example.autoservice.integration.error.NotificationCircuitOpenException;
import com.example.autoservice.integration.error.NotificationNotFoundException;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import com.example.autoservice.service.OrderNotificationsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Безпеку вимикаємо так само, як в інших WebMvc-тестах цього модуля.
// Обробник винятків (@RestControllerAdvice) підхоплюється автоматично.
@WebMvcTest(controllers = OrderNotificationsApiController.class,
        excludeAutoConfiguration = OAuth2ClientAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderNotificationsApiControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderNotificationsService service;

    @Test
    void countReturns200() throws Exception {
        when(service.count(5L)).thenReturn(3L);

        mockMvc.perform(get("/api/orders/5/notifications/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(5))
                .andExpect(jsonPath("$.count").value(3));
    }

    @Test
    void latestReturns200() throws Exception {
        when(service.latest(5L)).thenReturn(
                new NotificationInfo(7L, 5L, "ORDER_CREATED", "текст", LocalDateTime.of(2026, 11, 1, 12, 0)));

        mockMvc.perform(get("/api/orders/5/notifications/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventType").value("ORDER_CREATED"));
    }

    @Test
    void historyReturns200() throws Exception {
        when(service.history(5L)).thenReturn(List.of(
                new NotificationInfo(1L, 5L, "ORDER_CREATED", "текст", LocalDateTime.of(2026, 11, 1, 12, 0))));

        mockMvc.perform(get("/api/orders/5/notifications/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void notFoundExceptionBecomes404() throws Exception {
        when(service.latest(99L)).thenThrow(new NotificationNotFoundException("не знайдено", null));

        mockMvc.perform(get("/api/orders/99/notifications/latest"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void unavailableExceptionBecomes503() throws Exception {
        when(service.count(5L)).thenThrow(new NotificationServiceUnavailableException("недоступний"));

        mockMvc.perform(get("/api/orders/5/notifications/count"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    // Лаба №10: вимикач розімкнений -> 503 з поясненням причини
    @Test
    void circuitOpenExceptionBecomes503WithExplanation() throws Exception {
        when(service.count(5L)).thenThrow(new NotificationCircuitOpenException(
                "Сервіс сповіщень тимчасово недоступний: вимикач розімкнений", null));

        mockMvc.perform(get("/api/orders/5/notifications/count"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("вимикач")));
    }
}
