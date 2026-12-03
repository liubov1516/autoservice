package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.dto.RepairOrderDto;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

final class ReportTestSupport {

    private ReportTestSupport() {
    }

    static ReportProperties props() {
        return new ReportProperties(ZoneId.of("Europe/Kyiv"), 2, 500,
                new ReportProperties.Fonts("DejaVu Sans", "fonts/DejaVuSans.ttf", "fonts/DejaVuSans-Bold.ttf"),
                new ReportProperties.Discount(new BigDecimal("5000"), new BigDecimal("5")),
                new BigDecimal("20"));
    }

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);
    }

    static RepairOrderDto order(long id, String price, OrderStatus status) {
        RepairOrderDto d = new RepairOrderDto();
        d.setId(id);
        d.setClientName("Іваненко Іван");
        d.setCarModel("Škoda Octavia");
        d.setPlateNumber("AA1234BB");
        d.setDescription("Заміна масла & фільтра <ТО>");
        d.setStatus(status);
        d.setPrice(new BigDecimal(price));
        d.setCreatedAt(LocalDateTime.of(2026, 11, 20, 9, 30));
        return d;
    }
}
