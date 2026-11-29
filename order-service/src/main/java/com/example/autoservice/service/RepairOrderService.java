package com.example.autoservice.service;

import com.example.autoservice.aop.AuditCreation;
import com.example.autoservice.aop.PreventEditingCompletedOrder;
import com.example.autoservice.aop.TrackExecutionTime;
import com.example.autoservice.common.dto.RepairOrderDto;
import com.example.autoservice.common.dto.OrderStatus;
import com.example.autoservice.common.event.OrderCreatedEvent;
import com.example.autoservice.common.event.OrderDeletedEvent;
import com.example.autoservice.common.event.OrderStatusChangedEvent;
import com.example.autoservice.entity.RepairOrder;
import com.example.autoservice.mapper.RepairOrderMapper;
import com.example.autoservice.repository.RepairOrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RepairOrderService {

    private final RepairOrderRepository repository;
    private final RepairOrderMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    public RepairOrderService(RepairOrderRepository repository,
                              RepairOrderMapper mapper,
                              ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<RepairOrderDto> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RepairOrderDto findById(Long id) {
        return mapper.toDto(getEntity(id));
    }

    // AOP, аспект 2 (AfterReturning): після успішного створення записує подію в журнал аудиту
    @AuditCreation
    @Transactional
    public RepairOrderDto create(RepairOrderDto dto) {
        if (dto == null) {
            // обробник null
            throw new IllegalArgumentException("Дані замовлення не можуть бути null");
        } else if (dto.getPrice() != null && dto.getPrice().signum() < 0) {
            // гілка else if - обробка невалідного значення
            throw new IllegalArgumentException("Ціна ремонту не може бути від'ємною");
        }
        RepairOrder entity = mapper.toEntity(dto);
        RepairOrder saved = repository.save(entity);
        // Лише оголошуємо подію. У брокер вона піде після commit (див. OrderEventPublisher),
        // а якщо транзакцію відкотять - не піде зовсім.
        eventPublisher.publishEvent(new OrderCreatedEvent(UUID.randomUUID(), saved.getId(),
                saved.getClientName(), saved.getCarModel(), saved.getPlateNumber(), Instant.now()));
        return mapper.toDto(saved);
    }

    // AOP, аспект 3 (Before): забороняє редагування вже завершених (DONE) замовлень
    @PreventEditingCompletedOrder
    @Transactional
    public RepairOrderDto update(Long id, RepairOrderDto dto) {
        RepairOrder entity = getEntity(id);
        OrderStatus oldStatus = entity.getStatus();
        mapper.updateEntity(dto, entity);
        RepairOrder saved = repository.save(entity);
        // подію про статус - лише якщо статус справді змінився
        if (oldStatus != saved.getStatus()) {
            eventPublisher.publishEvent(new OrderStatusChangedEvent(UUID.randomUUID(), saved.getId(),
                    saved.getClientName(), oldStatus, saved.getStatus(), Instant.now()));
        }
        return mapper.toDto(saved);
    }

    // Захист №2: перевірка ролі прямо на методі. Працює незалежно від SecurityFilterChain.
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        RepairOrder entity = getEntity(id);
        repository.delete(entity);
        eventPublisher.publishEvent(new OrderDeletedEvent(UUID.randomUUID(), entity.getId(),
                entity.getClientName(), Instant.now()));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> stats() {
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("total", repository.count());
        for (OrderStatus status : OrderStatus.values()) {
            result.put(status.name(), repository.countByStatus(status));
        }
        return result;
    }

    // AOP, аспект 1 (Around): вимірює час виконання. Викликана ззовні (через проксі-біна) -
    // аспект спрацьовує, запис про тривалість з'являється в ExecutionTimeRecorder.
    @TrackExecutionTime(warnThresholdMs = 100)
    @Transactional(readOnly = true)
    public List<RepairOrderDto> findAllTracked() {
        return findAll();
    }

    // self-invocation (Лаба №4):
    // виклик "this.findAllTracked()" іде напряму на реальний об'єкт, минаючи Spring AOP-проксі,
    // тому ExecutionTimeAspect тут не спрацює
    @Transactional(readOnly = true)
    public List<RepairOrderDto> findAllViaSelfInvocation() {
        return this.findAllTracked();
    }

    private RepairOrder getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Замовлення не знайдено"));
    }
}
