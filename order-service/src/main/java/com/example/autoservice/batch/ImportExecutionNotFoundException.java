package com.example.autoservice.batch;

public class ImportExecutionNotFoundException extends RuntimeException {

    public ImportExecutionNotFoundException(long executionId) {
        super("Виконання імпорту #" + executionId + " не знайдено");
    }
}
