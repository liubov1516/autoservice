package com.example.autoservice.controller;

import com.example.autoservice.common.dto.RepairOrderDto;
import com.example.autoservice.idempotency.IdempotencyService;
import com.example.autoservice.service.RepairOrderService;
import com.example.autoservice.web.CurrentMechanic;
import com.example.autoservice.web.PostMappingCreated;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Map;

// REST API (захищається JWT)
@RestController
@RequestMapping("/api/orders")
public class RepairOrderApiController {

    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final int MAX_KEY_LENGTH = 200;

    private final RepairOrderService service;
    private final IdempotencyService idempotency;

    public RepairOrderApiController(RepairOrderService service, IdempotencyService idempotency) {
        this.service = service;
        this.idempotency = idempotency;
    }

    @GetMapping
    public List<RepairOrderDto> getAll() {
        return service.findAll();
    }

    // Точний літеральний шлях має пріоритет над /{id}, тому конфлікту з getOne() немає
    @GetMapping("/whoami")
    public Map<String, String> whoAmI(@CurrentMechanic String mechanicName) {
        return Map.of("mechanic", mechanicName);
    }

    @GetMapping("/{id}")
    public RepairOrderDto getOne(@PathVariable Long id) {
        return service.findById(id);
    }

    // Композитна анотація замінює пару @PostMapping + @ResponseStatus(CREATED).
    // Лаба №10: необов'язковий заголовок Idempotency-Key. Без нього запит працює як раніше;
    // із ним - повторний запит поверне ту саму відповідь без повторного створення замовлення.
    @PostMappingCreated
    public ResponseEntity<RepairOrderDto> create(
            @Valid @RequestBody RepairOrderDto dto,
            @RequestHeader(name = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            Principal principal) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return created(dto);
        }
        String key = idempotencyKey.trim();
        if (key.length() > MAX_KEY_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Idempotency-Key задовгий (максимум " + MAX_KEY_LENGTH + " символів)");
        }
        // ключ прив'язаний до користувача (для JWT - ідентифікатор sub)
        String user = principal == null ? "anonymous" : principal.getName();
        return idempotency.execute(user, key, RepairOrderDto.class, () -> created(dto));
    }

    private ResponseEntity<RepairOrderDto> created(RepairOrderDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dto));
    }

    @PutMapping("/{id}")
    public RepairOrderDto update(@PathVariable Long id, @Valid @RequestBody RepairOrderDto dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
