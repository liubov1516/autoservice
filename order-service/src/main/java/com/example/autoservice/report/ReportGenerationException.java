package com.example.autoservice.report;

// Помилка шаблону або рендерингу PDF. Клієнт отримує 500 з поясненням, а не частковий файл.
public class ReportGenerationException extends RuntimeException {
    public ReportGenerationException(String message, Throwable cause) {
        super(message, cause);
    }

    public ReportGenerationException(String message) {
        super(message);
    }
}
