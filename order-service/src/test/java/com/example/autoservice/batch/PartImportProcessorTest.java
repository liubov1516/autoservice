package com.example.autoservice.batch;

import com.example.autoservice.entity.SparePart;
import com.example.autoservice.repository.SparePartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PartImportProcessorTest {

    private SparePartRepository repository;
    private PartImportProcessor processor;

    @BeforeEach
    void setUp() {
        repository = mock(SparePartRepository.class);
        when(repository.findBySku("NEW-1")).thenReturn(Optional.empty());
        processor = new PartImportProcessor(repository);
    }

    private static PartCsvRow row(int line, String sku, String name, String price, String quantity) {
        return new PartCsvRow(line, sku, name, price, quantity);
    }

    private void assertInvalid(PartCsvRow row, int expectedLine, String reasonPart) {
        assertThatThrownBy(() -> processor.process(row))
                .isInstanceOfSatisfying(InvalidPartRowException.class, e -> {
                    assertThat(e.getLineNumber()).isEqualTo(expectedLine);
                    assertThat(e.getMessage()).contains(reasonPart);
                });
    }

    @Test
    void newSkuCreatesPartWithNormalizedSku() {
        SparePart created = processor.process(row(2, " new-1 ", " Фільтр ", "8.50", "12"));

        assertThat(created).isNotNull();
        assertThat(created.getSku()).isEqualTo("NEW-1");
        assertThat(created.getName()).isEqualTo("Фільтр");
        assertThat(created.getPrice()).isEqualByComparingTo("8.50");
        assertThat(created.getQuantity()).isEqualTo(12);
    }

    @Test
    void existingPartWithDifferentDataIsUpdatedInPlace() {
        SparePart existing = new SparePart("OLD-1", "Стара назва", new BigDecimal("10.00"), 5);
        when(repository.findBySku("OLD-1")).thenReturn(Optional.of(existing));

        SparePart result = processor.process(row(3, "OLD-1", "Нова назва", "11.00", "7"));

        assertThat(result).isSameAs(existing);
        assertThat(existing.getName()).isEqualTo("Нова назва");
        assertThat(existing.getPrice()).isEqualByComparingTo("11.00");
        assertThat(existing.getQuantity()).isEqualTo(7);
    }

    @Test
    void unchangedPartIsFilteredOutByReturningNull() {
        SparePart existing = new SparePart("SAME-1", "Фільтр", new BigDecimal("8.00"), 100);
        when(repository.findBySku("SAME-1")).thenReturn(Optional.of(existing));

        // "8" і "8.00" - те саме значення ціни
        assertThat(processor.process(row(4, "SAME-1", "Фільтр", "8", "100"))).isNull();
    }

    @Test
    void invalidRowsAreRejectedWithLineNumberAndReason() {
        assertInvalid(row(5, "", "Назва", "1.00", "1"), 5, "sku порожній");
        assertInvalid(row(6, "bad sku!", "Назва", "1.00", "1"), 6, "некоректний sku");
        assertInvalid(row(7, "OK-1", " ", "1.00", "1"), 7, "назва порожня");
        assertInvalid(row(8, "OK-1", "x".repeat(101), "1.00", "1"), 8, "назва задовга");
        assertInvalid(row(9, "OK-1", "Назва", "abc", "1"), 9, "не є числом");
        assertInvalid(row(10, "OK-1", "Назва", "-1.00", "1"), 10, "від'ємною");
        assertInvalid(row(11, "OK-1", "Назва", "1.234", "1"), 11, "знаки після коми");
        assertInvalid(row(12, "OK-1", "Назва", "123456789.00", "1"), 12, "занадто велика");
        assertInvalid(row(13, "OK-1", "Назва", "1.00", "1.5"), 13, "не є цілим числом");
        assertInvalid(row(14, "OK-1", "Назва", "1.00", "-3"), 14, "від'ємною");
    }

    @Test
    void duplicateSkuInsideOneFileIsRejectedWithReferenceToFirstLine() {
        assertThat(processor.process(row(2, "NEW-1", "Перший", "1.00", "1"))).isNotNull();

        assertInvalid(row(9, "new-1", "Дублікат", "2.00", "2"), 9, "уже було в рядку 2");
    }

    @Test
    void reprocessingTheSameLineAfterChunkRollbackIsNotADuplicate() {
        processor.process(row(2, "NEW-1", "Перший", "1.00", "1"));

        // після відкату chunk Spring Batch обробляє той самий рядок знову
        assertThat(processor.process(row(2, "NEW-1", "Перший", "1.00", "1"))).isNotNull();
    }

    @Test
    void invalidRowDoesNotRegisterItsSkuAsSeen() {
        assertInvalid(row(2, "NEW-1", "Назва", "abc", "1"), 2, "не є числом");

        assertThat(processor.process(row(3, "NEW-1", "Назва", "1.00", "1"))).isNotNull();
    }
}
