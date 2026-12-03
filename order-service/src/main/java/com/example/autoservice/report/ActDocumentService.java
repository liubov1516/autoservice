package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.dto.RepairOrderDto;
import com.example.autoservice.service.RepairOrderService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;

// Другий PDF-документ - "Акт виконаних робіт" - з ідемпотентним експортом.
// Перший запит із ключем Idempotency-Key генерує PDF і зберігає його в БД. Повторний запит із тим самим
// ключем (у т.ч. після перезапуску застосунку) повертає ЗБЕРЕЖЕНІ байти, а не генерує документ заново.
@Service
public class ActDocumentService {

    static final String DOC_TYPE = "ACT";
    private static final Pattern KEY_FORMAT = Pattern.compile("[A-Za-z0-9_-]{8,100}");

    public record Result(GeneratedDocument document, boolean replayed) {
    }

    private final GeneratedDocumentRepository repository;
    private final RepairOrderService orders;
    private final ReportViewFactory views;
    private final PdfReportRenderer renderer;
    private final Clock clock;

    public ActDocumentService(GeneratedDocumentRepository repository, RepairOrderService orders,
                              ReportViewFactory views, PdfReportRenderer renderer, Clock clock) {
        this.repository = repository;
        this.orders = orders;
        this.views = views;
        this.renderer = renderer;
        this.clock = clock;
    }

    // навмисно без @Transactional: рендер PDF не тримає з'єднання з БД
    public Result getOrCreate(Long orderId, String key) {
        if (key == null || !KEY_FORMAT.matcher(key).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Потрібен заголовок Idempotency-Key: 8-100 символів, лише літери, цифри, '-' і '_'");
        }
        var existing = repository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return replay(existing.get(), orderId);
        }

        RepairOrderDto order = orders.findById(orderId); // 404, якщо замовлення немає
        if (order.getStatus() != OrderStatus.DONE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Акт можна сформувати лише для виконаного замовлення (статус DONE)");
        }
        byte[] pdf = renderer.render("act.ftlx", views.act(order));
        GeneratedDocument doc = new GeneratedDocument(UUID.randomUUID(), key, DOC_TYPE, orderId,
                sha256(pdf), pdf, LocalDateTime.now(clock));
        try {
            repository.saveAndFlush(doc);
            return new Result(doc, false);
        } catch (DataIntegrityViolationException race) {
            // два паралельні запити з одним ключем: переможе один, інший віддасть збережене
            GeneratedDocument stored = repository.findByIdempotencyKey(key).orElseThrow(() -> race);
            return replay(stored, orderId);
        }
    }

    private Result replay(GeneratedDocument stored, Long orderId) {
        if (!stored.getOrderId().equals(orderId) || !DOC_TYPE.equals(stored.getDocType())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency-Key уже використано для іншого запиту");
        }
        return new Result(stored, true);
    }

    static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
