package com.example.autoservice.messaging;

import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.dto.RepairOrderDto;
import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.mapper.RepairOrderMapperImpl;
import com.example.autoservice.repository.RepairOrderRepository;
import com.example.autoservice.service.RepairOrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Сценарій 2: подія публікується ПІСЛЯ commit і не публікується, якщо дію відкочено.
// Справжні транзакції на вбудованій H2; замість RabbitMQ - записувач.
// NOT_SUPPORTED: тест не обгортається власною транзакцією, інакше commit ніколи б не настав.
@DataJpaTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Import({RepairOrderService.class, RepairOrderMapperImpl.class, OrderEventPublisher.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class OrderEventPublishingIntegrationTest {

    @TestConfiguration
    static class TestBeans {

        @Bean
        RecordingOrderEventSender orderEventSender() {
            return new RecordingOrderEventSender();
        }
    }

    @Autowired
    private RepairOrderService service;

    @Autowired
    private RepairOrderRepository repository;

    @Autowired
    private RecordingOrderEventSender sender;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
        sender.clear();
    }

    @Test
    void eventIsPublishedOnlyAfterTransactionCommit() {
        // Arrange
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        // Act
        transaction.executeWithoutResult(status -> {
            service.create(validDto());
            // транзакція ще не зафіксована - у брокер нічого не пішло
            assertThat(sender.sent).isEmpty();
        });

        // Assert: після commit - рівно одна подія, і запис справді є в БД
        assertThat(sender.sent).hasSize(1);
        assertThat(sender.sent.get(0).routingKey()).isEqualTo("order.created");
        assertThat(sender.sent.get(0).event()).isInstanceOf(OrderCreatedEvent.class);
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void rolledBackTransactionPublishesNoEvent() {
        // Arrange
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        // Act: дія виконується, але зовнішня транзакція відкочується
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            service.create(validDto());
            throw new IllegalStateException("відкат");
        })).isInstanceOf(IllegalStateException.class);

        // Assert: ні запису, ні події
        assertThat(sender.sent).isEmpty();
        assertThat(repository.count()).isZero();
    }

    @Test
    void failedBusinessActionPublishesNoEvent() {
        // Arrange: від'ємна ціна - сервіс відмовляє
        RepairOrderDto invalid = validDto();
        invalid.setPrice(new BigDecimal("-1.00"));

        // Act + Assert
        assertThatThrownBy(() -> service.create(invalid)).isInstanceOf(IllegalArgumentException.class);
        assertThat(sender.sent).isEmpty();
    }

    @Test
    void statusChangeAndDeletePublishTheirOwnEventsAfterCommit() {
        // Arrange
        Long id = service.create(validDto()).getId();
        sender.clear();

        // Act: зміна статусу
        RepairOrderDto changes = validDto();
        changes.setStatus(OrderStatus.DONE);
        service.update(id, changes);

        // Assert
        assertThat(sender.sent).hasSize(1);
        assertThat(sender.sent.get(0).routingKey()).isEqualTo("order.status-changed");

        // Act: видалення
        sender.clear();
        service.delete(id);

        // Assert
        assertThat(sender.sent).hasSize(1);
        assertThat(sender.sent.get(0).routingKey()).isEqualTo("order.deleted");
        assertThat(sender.sent.get(0).event()).isInstanceOf(OrderDeletedEvent.class);
    }

    private RepairOrderDto validDto() {
        RepairOrderDto dto = new RepairOrderDto();
        dto.setClientName("Іван Петренко");
        dto.setCarModel("Skoda Octavia");
        dto.setPlateNumber("AA1234BB");
        dto.setStatus(OrderStatus.NEW);
        dto.setPrice(new BigDecimal("1500.00"));
        return dto;
    }
}
