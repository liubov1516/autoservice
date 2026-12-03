package com.example.autoservice.batch;

import java.time.LocalDateTime;

// Стан виконання імпорту та лічильники кроку: прочитано / записано / відфільтровано / пропущено.
public record ImportStatus(long executionId,
                           String fileName,
                           String status,
                           String exitCode,
                           LocalDateTime startTime,
                           LocalDateTime endTime,
                           long read,
                           long write,
                           long filter,
                           long skip,
                           long readSkip,
                           long processSkip,
                           long writeSkip) {
}
