package com.example.autoservice.report;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {OrderDocumentController.class, AdminReportController.class},
        excludeAutoConfiguration = OAuth2ClientAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
class ReportControllersWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderReportService reports;

    @MockBean
    private ActDocumentService acts;

    @Test
    void documentIsReturnedAsPdf() throws Exception {
        when(reports.orderDocumentPdf(1L)).thenReturn("%PDF-1.7 ok".getBytes());

        mockMvc.perform(get("/api/orders/1/document.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("order-1.pdf")));
    }

    @Test
    void renderingFailureGivesJsonErrorNotAFile() throws Exception {
        when(reports.orderDocumentPdf(1L)).thenThrow(new ReportGenerationException("boom", new RuntimeException()));

        mockMvc.perform(get("/api/orders/1/document.pdf").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500));
    }

    @Test
    void tooManyRowsGives422WithExplanation() throws Exception {
        when(reports.ordersReportPdf(null)).thenThrow(new ReportTooLargeException(5000, 2000));

        mockMvc.perform(get("/api/admin/reports/orders.pdf"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("ліміт")));
    }

    @Test
    void actReplayIsMarkedInHeaders() throws Exception {
        GeneratedDocument doc = new GeneratedDocument(UUID.randomUUID(), "key-12345678", "ACT", 5L, "abc",
                "%PDF-1.7 stored".getBytes(), LocalDateTime.of(2026, 12, 3, 12, 0));
        when(acts.getOrCreate(5L, "key-12345678")).thenReturn(new ActDocumentService.Result(doc, true));

        mockMvc.perform(post("/api/orders/5/act").header("Idempotency-Key", "key-12345678"))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(header().string("X-Document-Sha256", "abc"));
    }
}
