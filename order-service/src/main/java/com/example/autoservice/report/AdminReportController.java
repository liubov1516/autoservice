package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

// /api/admin/** закритий для не-ADMIN у SecurityFilterChain (apiSecurity)
@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    private final OrderReportService reports;

    public AdminReportController(OrderReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/orders.pdf")
    public ResponseEntity<byte[]> ordersPdf(@RequestParam(required = false) OrderStatus status) {
        byte[] content = reports.ordersReportPdf(status);
        return OrderDocumentController.pdf(content, "orders-report.pdf").body(content);
    }

    // Пишемо прямо у потік відповіді в потоці запиту (без StreamingResponseBody: так безпека
    // не перевіряється вдруге на async-dispatch). У пам'яті - лише одна порція рядків.
    @GetMapping("/orders.csv")
    public void ordersCsv(@RequestParam(required = false) OrderStatus status,
                          HttpServletResponse response) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"orders.csv\"");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        reports.writeOrdersCsv(status, response.getOutputStream());
    }
}
