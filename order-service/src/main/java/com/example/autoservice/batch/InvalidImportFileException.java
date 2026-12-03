package com.example.autoservice.batch;

// Ім'я файлу небезпечне або некоректне (path traversal, не .csv, шляхові символи, вихід за межі каталогу). -> 400
public class InvalidImportFileException extends RuntimeException {

    public InvalidImportFileException(String message) {
        super(message);
    }
}
