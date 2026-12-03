package com.example.autoservice.integration.error;

// "Недоступно": відмова з'єднання, тайм-аут/deadline, будь-яка 5xx або статус, відмінний від NOT_FOUND.
// Обробник перетворює на відповідь 503.
public class NotificationServiceUnavailableException extends RuntimeException {

    public NotificationServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    public NotificationServiceUnavailableException(String message) {
        super(message);
    }
}
