package com.example.autoservice.batch;

// Сирий рядок CSV: усе - текст, щоб помилки формату виявляв і описував processor. lineNumber - номер рядка у файлі.
public record PartCsvRow(int lineNumber, String sku, String name, String price, String quantity) {
}
