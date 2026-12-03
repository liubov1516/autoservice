package com.example.autoservice.batch;

// Повторний імпорт того самого файлу (або імпорт уже виконується). -> 409
public class ImportConflictException extends RuntimeException {

    public ImportConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
