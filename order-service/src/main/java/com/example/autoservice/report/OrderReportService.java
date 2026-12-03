package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.dto.RepairOrderDto;
import com.example.autoservice.entity.RepairOrder;
import com.example.autoservice.mapper.RepairOrderMapper;
import com.example.autoservice.repository.RepairOrderRepository;
import com.example.autoservice.service.RepairOrderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class OrderReportService {

    private final RepairOrderService orders;
    private final RepairOrderRepository repository;
    private final RepairOrderMapper mapper;
    private final ReportViewFactory views;
    private final PdfReportRenderer renderer;
    private final ReportProperties props;

    public OrderReportService(RepairOrderService orders, RepairOrderRepository repository, RepairOrderMapper mapper,
                              ReportViewFactory views, PdfReportRenderer renderer, ReportProperties props) {
        this.orders = orders;
        this.repository = repository;
        this.mapper = mapper;
        this.views = views;
        this.renderer = renderer;
        this.props = props;
    }

    /** Рахунок-квитанція для клієнта. Незнайдене замовлення -> 404 (з RepairOrderService). */
    public byte[] orderDocumentPdf(Long id) {
        RepairOrderDto order = orders.findById(id);
        return renderer.render("order-document.ftlx", views.orderDocument(order));
    }

    /** Адміністративний PDF-звіт. Якщо записів більше за report.max-rows - ReportTooLargeException. */
    public byte[] ordersReportPdf(OrderStatus status) {
        int limit = props.maxRows();
        // читаємо на один запис більше за ліміт: цього достатньо, щоб дізнатись про перевищення
        List<RepairOrder> rows = fetch(status, 0L, limit + 1);
        if (rows.size() > limit) {
            long total = status == null ? repository.count() : repository.countByStatus(status);
            throw new ReportTooLargeException(total, limit);
        }
        List<RepairOrderDto> dtos = rows.stream().map(mapper::toDto).toList();
        return renderer.render("orders-report.ftlx", views.ordersReport(dtos, status));
    }

    /** CSV потоком: з БД читаємо порціями (keyset), у пам'яті - лише одна порція; ліміт рядків не потрібен. */
    public void writeOrdersCsv(OrderStatus status, OutputStream target) throws IOException {
        int pageSize = props.csvPageSize();
        Writer w = new OutputStreamWriter(target, StandardCharsets.UTF_8);
        w.write('\uFEFF'); // BOM, щоб Excel правильно прочитав кирилицю
        w.write(String.join(String.valueOf(CsvFormat.DELIMITER),
                "ID", "Клієнт", "Автомобіль", "Номер", "Статус", "Ціна", "Створено", "Опис"));
        w.write("\r\n");
        long lastId = 0;
        while (true) {
            List<RepairOrder> page = fetch(status, lastId, pageSize);
            for (RepairOrder o : page) {
                RepairOrderDto d = mapper.toDto(o);
                BigDecimal price = d.getPrice() == null ? BigDecimal.ZERO : d.getPrice();
                w.write(String.join(String.valueOf(CsvFormat.DELIMITER),
                        String.valueOf(d.getId()),
                        CsvFormat.text(d.getClientName()),
                        CsvFormat.text(d.getCarModel()),
                        CsvFormat.text(d.getPlateNumber()),
                        ReportViewFactory.statusLabel(d.getStatus()),
                        price.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ','),
                        views.dateTime(d.getCreatedAt()),
                        CsvFormat.text(d.getDescription())));
                w.write("\r\n");
                lastId = d.getId();
            }
            w.flush();
            if (page.size() < pageSize) {
                break;
            }
        }
        w.flush();
    }

    private List<RepairOrder> fetch(OrderStatus status, long afterId, int size) {
        PageRequest page = PageRequest.of(0, size);
        return status == null
                ? repository.findByIdGreaterThanOrderByIdAsc(afterId, page)
                : repository.findByStatusAndIdGreaterThanOrderByIdAsc(status, afterId, page);
    }
}
