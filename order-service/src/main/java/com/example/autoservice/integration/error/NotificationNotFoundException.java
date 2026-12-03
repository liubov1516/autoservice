package com.example.autoservice.integration.error;

// "Не знайдено": HTTP 404 або gRPC NOT_FOUND. Обробник перетворює на відповідь 404.
public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
