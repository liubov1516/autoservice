package com.example.autoservice.batch;

// Ім'я коректне, але файлу в каталозі імпорту немає. -> 404 (повний шлях клієнту не показуємо)
public class ImportFileNotFoundException extends RuntimeException {

    public ImportFileNotFoundException(String fileName) {
        super("Файл '" + fileName + "' не знайдено в каталозі імпорту");
    }
}
