package com.example.autoservice.report;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.ZoneId;

// Параметри звітів (префікс report в application.yml). Неправильні значення - застосунок не стартує.
@Validated
@ConfigurationProperties(prefix = "report")
public record ReportProperties(
        @NotNull ZoneId zone,
        @Min(1) int maxRows,
        @Min(1) @Max(5000) int csvPageSize,
        @Valid @NotNull Fonts fonts,
        @Valid @NotNull Discount discount,
        @NotNull @DecimalMin("0") BigDecimal vatPercent) {

    public record Fonts(@NotBlank String family, @NotBlank String regular, @NotBlank String bold) {
    }

    public record Discount(@NotNull @DecimalMin("0") BigDecimal threshold,
                           @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal percent) {
    }
}
