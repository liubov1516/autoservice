package com.example.autoservice.idempotency;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.dto.RepairOrderDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Без зовнішньої тестової транзакції: сервіс сам відкриває й комітить транзакції, як у реальному застосунку.
@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import({IdempotencyService.class, IdempotencyServiceIntegrationTest.Beans.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class IdempotencyServiceIntegrationTest {

    @TestConfiguration
    static class Beans {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().findAndAddModules().build();
        }
    }

    @Autowired
    private IdempotencyService service;

    @Autowired
    private IdempotencyRecordRepository repository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
    }

    @Test
    void secondRequestWithSameKeyReturnsSameResponseWithoutRunningActionAgain() {
        AtomicInteger executions = new AtomicInteger();

        ResponseEntity<RepairOrderDto> first = service.execute("alice", "key-1", RepairOrderDto.class,
                () -> created(executions.incrementAndGet()));
        ResponseEntity<RepairOrderDto> second = service.execute("alice", "key-1", RepairOrderDto.class,
                () -> created(executions.incrementAndGet()));

        assertThat(executions).hasValue(1);               // повторного створення немає
        assertThat(first.getBody().getId()).isEqualTo(1L);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(second.getBody().getId()).isEqualTo(1L);   // та сама відповідь
        assertThat(second.getBody().getClientName()).isEqualTo("Клієнт 1");
        assertThat(second.getHeaders().getFirst(IdempotencyService.REPLAYED_HEADER)).isEqualTo("true");
        assertThat(first.getHeaders().containsKey(IdempotencyService.REPLAYED_HEADER)).isFalse();
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void sameKeyFromDifferentUsersIsTwoSeparateRequests() {
        AtomicInteger executions = new AtomicInteger();

        ResponseEntity<RepairOrderDto> alice = service.execute("alice", "shared-key", RepairOrderDto.class,
                () -> created(executions.incrementAndGet()));
        ResponseEntity<RepairOrderDto> bob = service.execute("bob", "shared-key", RepairOrderDto.class,
                () -> created(executions.incrementAndGet()));

        assertThat(executions).hasValue(2);
        assertThat(alice.getBody().getId()).isEqualTo(1L);
        assertThat(bob.getBody().getId()).isEqualTo(2L);
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void differentKeysOfSameUserAreSeparateRequests() {
        AtomicInteger executions = new AtomicInteger();

        service.execute("alice", "k1", RepairOrderDto.class, () -> created(executions.incrementAndGet()));
        service.execute("alice", "k2", RepairOrderDto.class, () -> created(executions.incrementAndGet()));

        assertThat(executions).hasValue(2);
    }

    @Test
    void serverErrorResponsesAreNotStoredSoClientCanRetry() {
        AtomicInteger executions = new AtomicInteger();

        ResponseEntity<RepairOrderDto> failed = service.execute("alice", "key-5xx", RepairOrderDto.class, () -> {
            executions.incrementAndGet();
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).<RepairOrderDto>build();
        });
        assertThat(failed.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(repository.count()).isZero();

        ResponseEntity<RepairOrderDto> retried = service.execute("alice", "key-5xx", RepairOrderDto.class,
                () -> created(executions.incrementAndGet()));

        assertThat(executions).hasValue(2);               // повторний запит виконався заново
        assertThat(retried.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void exceptionFromActionIsPropagatedAndNothingIsStored() {
        assertThatThrownBy(() -> service.execute("alice", "key-err", RepairOrderDto.class, () -> {
            throw new IllegalStateException("збій під час створення");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(repository.count()).isZero();
    }

    @Test
    void concurrentRequestThatLosesTheRaceReturnsTheWinnersResponse() {
        TransactionTemplate otherInstance = new TransactionTemplate(transactionManager);
        otherInstance.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        // Поки наш запит "працює", інший запит із тим самим ключем встигає зберегти свою відповідь.
        ResponseEntity<RepairOrderDto> result = service.execute("alice", "race", RepairOrderDto.class, () -> {
            otherInstance.executeWithoutResult(status -> repository.saveAndFlush(new IdempotencyRecord(
                    "alice", "race", 201,
                    "{\"id\":99,\"clientName\":\"Переможець\",\"carModel\":\"X\",\"plateNumber\":\"AA1111BB\",\"status\":\"NEW\"}",
                    LocalDateTime.now())));
            return created(2);
        });

        assertThat(result.getBody().getId()).isEqualTo(99L);
        assertThat(result.getBody().getClientName()).isEqualTo("Переможець");
        assertThat(repository.count()).isEqualTo(1);       // другого запису немає
    }

    private static ResponseEntity<RepairOrderDto> created(int number) {
        RepairOrderDto dto = new RepairOrderDto();
        dto.setId((long) number);
        dto.setClientName("Клієнт " + number);
        dto.setCarModel("Skoda");
        dto.setPlateNumber("AA000" + number + "BB");
        dto.setStatus(OrderStatus.NEW);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }
}
