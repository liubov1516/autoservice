package com.example.autoservice.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public record MechanicDto(Long id,
                          @NotBlank String fullName,
                          String specialization,
                          boolean active,
                          LocalDateTime createdAt,
                          String createdBy,
                          LocalDateTime updatedAt,
                          String updatedBy) {
}
