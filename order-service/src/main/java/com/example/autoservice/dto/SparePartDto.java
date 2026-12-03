package com.example.autoservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// sku не змінюється через PUT (це бізнес-ключ); audit-поля лише для читання.
public record SparePartDto(Long id,
                           String sku,
                           @NotBlank String name,
                           @NotNull @PositiveOrZero BigDecimal price,
                           @PositiveOrZero int quantity,
                           LocalDateTime createdAt,
                           String createdBy,
                           LocalDateTime updatedAt,
                           String updatedBy) {
}
