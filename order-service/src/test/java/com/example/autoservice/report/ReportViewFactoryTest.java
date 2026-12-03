package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReportViewFactoryTest {

    private final ReportViewFactory factory = new ReportViewFactory(ReportTestSupport.clock(), ReportTestSupport.props());

    @Test
    void discountAppliesFromThresholdAndTotalsAreComputedInJava() {
        OrderDocumentView v = factory.orderDocument(ReportTestSupport.order(1, "6000", OrderStatus.DONE));

        assertThat(v.hasDiscount).isTrue();
        assertThat(v.discount).startsWith("300,00");
        assertThat(v.total).startsWith("5").contains("700,00");
        assertThat(v.vat).contains("950,00"); // 5700 * 20 / 120
    }

    @Test
    void noDiscountBelowThreshold() {
        OrderDocumentView v = factory.orderDocument(ReportTestSupport.order(1, "4999.99", OrderStatus.NEW));

        assertThat(v.hasDiscount).isFalse();
        assertThat(v.total).isEqualTo(v.subtotal);
    }

    @Test
    void datesAreConvertedToReportZone() {
        // 12:00 за UTC-годинником сервера = 14:00 у Києві взимку (UTC+2)
        String formatted = factory.dateTime(java.time.LocalDateTime.of(2026, 12, 3, 12, 0));
        assertThat(formatted).isEqualTo("03.12.2026 14:00");
    }

    @Test
    void missingPriceIsTreatedAsZero() {
        var order = ReportTestSupport.order(1, "0", OrderStatus.NEW);
        order.setPrice(null);
        assertThat(factory.orderDocument(order).total).startsWith("0,00");
    }
}
