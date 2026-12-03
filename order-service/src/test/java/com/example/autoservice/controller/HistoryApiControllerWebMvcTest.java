package com.example.autoservice.controller;

import com.example.autoservice.audit.AuditHistoryService;
import com.example.autoservice.audit.RevisionView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Роль ADMIN для /api/admin/** забезпечує SecurityFilterChain (існує з попередніх лаб); тут перевіряємо контракт endpoint-а.
@WebMvcTest(controllers = HistoryApiController.class, excludeAutoConfiguration = OAuth2ClientAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
class HistoryApiControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuditHistoryService history;

    @Test
    void returnsVersionsWithAuthorAndTime() throws Exception {
        when(history.history("orders", 5L)).thenReturn(List.of(
                new RevisionView(1, Instant.parse("2026-12-01T10:00:00Z"), "alice", "ADD", Map.of("status", "NEW")),
                new RevisionView(2, Instant.parse("2026-12-02T11:30:00Z"), "bob", "MOD", Map.of("status", "DONE"))));

        mockMvc.perform(get("/api/admin/history/orders/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].revision").value(1))
                .andExpect(jsonPath("$[0].author").value("alice"))
                .andExpect(jsonPath("$[0].type").value("ADD"))
                .andExpect(jsonPath("$[1].author").value("bob"))
                .andExpect(jsonPath("$[1].entity.status").value("DONE"));
    }

    @Test
    void unknownTypeOrIdIs404() throws Exception {
        when(history.history("cars", 1L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Невідомий тип"));

        mockMvc.perform(get("/api/admin/history/cars/1")).andExpect(status().isNotFound());
    }
}
