package com.example.autoservice.report;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Документи для клієнта (JWT, будь-який автентифікований користувач)
@RestController
@RequestMapping("/api/orders/{id}")
public class OrderDocumentController {

    private final OrderReportService reports;
    private final ActDocumentService acts;

    public OrderDocumentController(OrderReportService reports, ActDocumentService acts) {
        this.reports = reports;
        this.acts = acts;
    }

    @GetMapping("/document.pdf")
    public ResponseEntity<byte[]> document(@PathVariable Long id) {
        byte[] content = reports.orderDocumentPdf(id);
        return pdf(content, "order-" + id + ".pdf").body(content);
    }

    // Ідемпотентний експорт: той самий Idempotency-Key -> той самий збережений файл
    @PostMapping("/act")
    public ResponseEntity<byte[]> act(@PathVariable Long id,
                                      @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        ActDocumentService.Result result = acts.getOrCreate(id, key);
        GeneratedDocument doc = result.document();
        return pdf(doc.getContent(), "act-" + id + ".pdf")
                .header("Idempotency-Key", doc.getIdempotencyKey())
                .header("Idempotent-Replayed", String.valueOf(result.replayed()))
                .header("X-Document-Id", doc.getId().toString())
                .header("X-Document-Sha256", doc.getSha256())
                .header("X-Document-Created-At", doc.getCreatedAt().toString())
                .body(doc.getContent());
    }

    static ResponseEntity.BodyBuilder pdf(byte[] content, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(content.length)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(filename).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store");
    }
}
