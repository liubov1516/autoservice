package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.dto.RepairOrderDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

// Уся логіка друку - тут, у Java: часова зона, формат дат і сум, знижка, ПДВ, підсумки.
@Component
public class ReportViewFactory {

    private static final Locale UK = Locale.forLanguageTag("uk-UA");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", UK);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final Clock clock;
    private final ReportProperties props;

    public ReportViewFactory(Clock clock, ReportProperties props) {
        this.clock = clock;
        this.props = props;
    }

    public OrderDocumentView orderDocument(RepairOrderDto order) {
        return build(order, "Рахунок-квитанція", "RO-");
    }

    public OrderDocumentView act(RepairOrderDto order) {
        return build(order, "Акт виконаних робіт", "ACT-");
    }

    private OrderDocumentView build(RepairOrderDto o, String title, String prefix) {
        BigDecimal subtotal = (o.getPrice() == null ? BigDecimal.ZERO : o.getPrice()).setScale(2, RoundingMode.HALF_UP);

        ReportProperties.Discount cfg = props.discount();
        boolean hasDiscount = subtotal.signum() > 0
                && cfg.percent().signum() > 0
                && subtotal.compareTo(cfg.threshold()) >= 0;
        BigDecimal discount = hasDiscount
                ? subtotal.multiply(cfg.percent()).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2);
        BigDecimal total = subtotal.subtract(discount);
        // ПДВ уже включений у суму: ПДВ = сума * ставка / (100 + ставка)
        BigDecimal vat = total.multiply(props.vatPercent())
                .divide(HUNDRED.add(props.vatPercent()), 2, RoundingMode.HALF_UP);

        String work = (o.getDescription() == null || o.getDescription().isBlank())
                ? "Ремонтні роботи" : o.getDescription().trim();
        List<DocumentLine> lines = List.of(
                new DocumentLine(1, work, "1", money(subtotal), money(subtotal)));

        return new OrderDocumentView(
                prefix + String.format("%06d", o.getId()),
                title,
                dateTime(LocalDateTime.now(clock)),
                props.zone().getId(),
                o.getClientName(),
                o.getCarModel(),
                o.getPlateNumber(),
                statusLabel(o.getStatus()),
                dateTime(o.getCreatedAt()),
                lines,
                money(subtotal),
                hasDiscount,
                "Знижка " + cfg.percent().stripTrailingZeros().toPlainString() + "%",
                money(discount),
                "У т.ч. ПДВ " + props.vatPercent().stripTrailingZeros().toPlainString() + "%",
                money(vat),
                money(total));
    }

    public OrdersReportView ordersReport(List<RepairOrderDto> orders, OrderStatus filter) {
        BigDecimal sum = BigDecimal.ZERO;
        java.util.ArrayList<OrdersReportView.Row> rows = new java.util.ArrayList<>(orders.size());
        for (RepairOrderDto o : orders) {
            BigDecimal price = o.getPrice() == null ? BigDecimal.ZERO : o.getPrice();
            sum = sum.add(price);
            rows.add(new OrdersReportView.Row(o.getId(), o.getClientName(), o.getCarModel(),
                    o.getPlateNumber(), statusLabel(o.getStatus()), dateTime(o.getCreatedAt()), money(price)));
        }
        return new OrdersReportView(
                "Звіт: список замовлень",
                dateTime(LocalDateTime.now(clock)),
                props.zone().getId(),
                filter == null ? "усі статуси" : statusLabel(filter),
                rows.size(),
                money(sum),
                rows);
    }

    /** LocalDateTime у БД записано в зоні сервера (clock); для друку переводимо в зону звітів. */
    public String dateTime(LocalDateTime value) {
        if (value == null) {
            return "—";
        }
        ZoneId serverZone = clock.getZone();
        return DATE_TIME.format(value.atZone(serverZone).withZoneSameInstant(props.zone()));
    }

    public static String money(BigDecimal value) {
        NumberFormat nf = NumberFormat.getNumberInstance(UK);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(value) + " грн";
    }

    public static String statusLabel(OrderStatus status) {
        if (status == null) {
            return "—";
        }
        return switch (status) {
            case NEW -> "Нове";
            case IN_PROGRESS -> "У роботі";
            case DONE -> "Виконано";
        };
    }
}
