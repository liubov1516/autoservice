package com.example.autoservice.controller;

import com.example.autoservice.batch.ImportConflictException;
import com.example.autoservice.batch.ImportExecutionNotFoundException;
import com.example.autoservice.batch.ImportFileNotFoundException;
import com.example.autoservice.batch.ImportStatus;
import com.example.autoservice.batch.InvalidImportFileException;
import com.example.autoservice.batch.PartsImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ImportApiController.class, excludeAutoConfiguration = OAuth2ClientAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
class ImportApiControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartsImportService importService;

    @Test
    void startReturns202WithExecutionIdAndStatusLocation() throws Exception {
        when(importService.start("parts.csv", false)).thenReturn(17L);

        mockMvc.perform(post("/api/admin/imports/parts").param("fileName", "parts.csv"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "/api/admin/imports/17"))
                .andExpect(jsonPath("$.executionId").value(17))
                .andExpect(jsonPath("$.statusUrl").value("/api/admin/imports/17"));
    }

    @Test
    void allowRerunParameterIsPassedThrough() throws Exception {
        when(importService.start("parts.csv", true)).thenReturn(18L);

        mockMvc.perform(post("/api/admin/imports/parts").param("fileName", "parts.csv").param("allowRerun", "true"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.executionId").value(18));
    }

    @Test
    void repeatedImportOfSameFileIs409() throws Exception {
        when(importService.start("parts.csv", false))
                .thenThrow(new ImportConflictException("Файл уже імпортовано. Для повтору передайте allowRerun=true", null));

        mockMvc.perform(post("/api/admin/imports/parts").param("fileName", "parts.csv"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("allowRerun")));
    }

    @Test
    void dangerousFileNameIs400() throws Exception {
        when(importService.start("../secret.csv", false)).thenThrow(new InvalidImportFileException("Некоректне ім'я файлу"));

        mockMvc.perform(post("/api/admin/imports/parts").param("fileName", "../secret.csv"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingFileIs404AndMissingFileNameParameterIs400() throws Exception {
        when(importService.start("none.csv", false)).thenThrow(new ImportFileNotFoundException("none.csv"));

        mockMvc.perform(post("/api/admin/imports/parts").param("fileName", "none.csv")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/admin/imports/parts")).andExpect(status().isBadRequest());
    }

    @Test
    void statusEndpointReturnsCounters() throws Exception {
        when(importService.status(17L)).thenReturn(new ImportStatus(17L, "parts.csv", "COMPLETED", "COMPLETED",
                LocalDateTime.of(2026, 12, 3, 10, 0), LocalDateTime.of(2026, 12, 3, 10, 1), 5, 3, 1, 2, 1, 1, 0));

        mockMvc.perform(get("/api/admin/imports/17"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.read").value(5))
                .andExpect(jsonPath("$.write").value(3))
                .andExpect(jsonPath("$.filter").value(1))
                .andExpect(jsonPath("$.skip").value(2));
    }

    @Test
    void statusOfUnknownExecutionIs404() throws Exception {
        when(importService.status(99L)).thenThrow(new ImportExecutionNotFoundException(99L));

        mockMvc.perform(get("/api/admin/imports/99")).andExpect(status().isNotFound());
    }
}
