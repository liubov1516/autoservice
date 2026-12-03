package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.service.RepairOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ActDocumentServiceTest {

    private GeneratedDocumentRepository repository;
    private RepairOrderService orders;
    private PdfReportRenderer renderer;
    private ActDocumentService service;

    @BeforeEach
    void setUp() {
        repository = mock(GeneratedDocumentRepository.class);
        orders = mock(RepairOrderService.class);
        renderer = mock(PdfReportRenderer.class);
        service = new ActDocumentService(repository, orders,
                new ReportViewFactory(ReportTestSupport.clock(), ReportTestSupport.props()),
                renderer, ReportTestSupport.clock());
    }

    @Test
    void firstRequestRendersAndStoresDocument() {
        when(repository.findByIdempotencyKey("key-12345678")).thenReturn(Optional.empty());
        when(orders.findById(5L)).thenReturn(ReportTestSupport.order(5, "100", OrderStatus.DONE));
        when(renderer.render(anyString(), any())).thenReturn("%PDF-1.7 test".getBytes());

        ActDocumentService.Result result = service.getOrCreate(5L, "key-12345678");

        assertThat(result.replayed()).isFalse();
        verify(repository).saveAndFlush(any(GeneratedDocument.class));
    }

    @Test
    void repeatedKeyReturnsStoredBytesWithoutRendering() {
        byte[] stored = "%PDF-1.7 stored".getBytes();
        GeneratedDocument doc = new GeneratedDocument(UUID.randomUUID(), "key-12345678", "ACT", 5L,
                ActDocumentService.sha256(stored), stored, LocalDateTime.of(2026, 12, 3, 12, 0));
        when(repository.findByIdempotencyKey("key-12345678")).thenReturn(Optional.of(doc));

        ActDocumentService.Result result = service.getOrCreate(5L, "key-12345678");

        assertThat(result.replayed()).isTrue();
        assertThat(result.document().getContent()).isEqualTo(stored);
        verifyNoInteractions(renderer, orders);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void sameKeyForAnotherOrderIsConflict() {
        GeneratedDocument doc = new GeneratedDocument(UUID.randomUUID(), "key-12345678", "ACT", 5L,
                "x", new byte[]{1}, LocalDateTime.now());
        when(repository.findByIdempotencyKey("key-12345678")).thenReturn(Optional.of(doc));

        assertThatThrownBy(() -> service.getOrCreate(6L, "key-12345678"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409");
    }

    @Test
    void actIsOnlyForDoneOrders() {
        when(repository.findByIdempotencyKey("key-12345678")).thenReturn(Optional.empty());
        when(orders.findById(5L)).thenReturn(ReportTestSupport.order(5, "100", OrderStatus.NEW));

        assertThatThrownBy(() -> service.getOrCreate(5L, "key-12345678"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409");
        verifyNoInteractions(renderer);
    }

    @Test
    void missingOrBadKeyIsRejected() {
        assertThatThrownBy(() -> service.getOrCreate(5L, null)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.getOrCreate(5L, "short")).isInstanceOf(ResponseStatusException.class);
    }
}
