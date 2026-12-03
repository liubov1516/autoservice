package com.example.autoservice.integration.error;

// Лаба №10: виклик ВІДХИЛЕНО автоматичним вимикачем (Circuit Breaker розімкнений) і до notification-service
// навіть не дійшов. Свідомо НЕ є нащадком NotificationServiceUnavailableException: це інша ситуація
// ("не пробували, бо вимикач розімкнений"), а не звичайна помилка виконання виклику.
// Обробник винятків перетворює її на відповідь 503 з поясненням причини.
public class NotificationCircuitOpenException extends RuntimeException {

    public NotificationCircuitOpenException(String message, Throwable cause) {
        super(message, cause);
    }
}
