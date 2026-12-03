package com.example.autoservice.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Supplier;

// Лаба №10: ключ ідемпотентності.
//  * перший запит (user, key): виконується дія, відповідь зберігається;
//  * повторний запит: повертається ТА САМА збережена відповідь, дія НЕ виконується (дубліката немає);
//  * ключ прив'язаний до користувача;
//  * відповіді 5xx не зберігаються (і якщо дія кинула виняток - теж), тож клієнт може повторити запит.
//
// Дія і запис відповіді виконуються в ОДНІЙ транзакції: або створено і об'єкт, і запис про ключ, або нічого.
// Якщо два однакові запити прийшли одночасно, унікальний індекс (user_name, idempotency_key) пропустить
// лише один; транзакція другого відкотиться (його об'єкт не створиться), і він поверне відповідь першого.
@Service
public class IdempotencyService {

    public static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transaction;

    public IdempotencyService(IdempotencyRecordRepository repository,
                              ObjectMapper objectMapper,
                              PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    public <T> ResponseEntity<T> execute(String user, String key, Class<T> bodyType,
                                         Supplier<ResponseEntity<T>> action) {
        Optional<IdempotencyRecord> existing = repository.findByUserNameAndIdempotencyKey(user, key);
        if (existing.isPresent()) {
            return replay(existing.get(), bodyType);
        }
        try {
            return transaction.execute(status -> runAndStore(user, key, action));
        } catch (DataIntegrityViolationException e) {
            // одночасний запит із тим самим ключем устиг першим - віддаємо його відповідь
            return repository.findByUserNameAndIdempotencyKey(user, key)
                    .map(record -> replay(record, bodyType))
                    .orElseThrow(() -> e);
        }
    }

    private <T> ResponseEntity<T> runAndStore(String user, String key, Supplier<ResponseEntity<T>> action) {
        // виняток із action відкочує транзакцію, і нічого не зберігається
        ResponseEntity<T> response = action.get();
        if (!response.getStatusCode().is5xxServerError()) {
            repository.saveAndFlush(new IdempotencyRecord(user, key, response.getStatusCode().value(),
                    serialize(response.getBody()), LocalDateTime.now()));
        }
        return response;
    }

    private <T> ResponseEntity<T> replay(IdempotencyRecord record, Class<T> bodyType) {
        return ResponseEntity.status(record.getResponseStatus())
                .header(REPLAYED_HEADER, "true")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(deserialize(record.getResponseBody(), bodyType));
    }

    private String serialize(Object body) {
        if (body == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не вдалося серіалізувати відповідь для ключа ідемпотентності", e);
        }
    }

    private <T> T deserialize(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не вдалося прочитати збережену відповідь", e);
        }
    }
}
