package com.example.autoservice.batch;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Усі параметри імпорту - з application.yml (префікс parts-import). Значень за замовчуванням у коді немає.
@Validated
@ConfigurationProperties(prefix = "parts-import")
public class PartsImportProperties {

    /** Каталог, з якого дозволено імпортувати файли (клієнт передає лише ІМ'Я файлу в цьому каталозі). */
    @NotBlank
    private String directory;

    /** Розмір chunk: скільки записів обробляється й комітиться однією транзакцією. */
    @Min(1)
    private int chunkSize;

    /** Максимальна кількість пропущених (некоректних) рядків; більше - імпорт завершується помилкою. */
    @Min(0)
    private int skipLimit;

    /** Власний identity імпорту: це ім'я бачимо в createdBy/updatedBy та в авторі ревізії. */
    @NotBlank
    private String identity;

    public String getDirectory() { return directory; }
    public void setDirectory(String directory) { this.directory = directory; }

    public int getChunkSize() { return chunkSize; }
    public void setChunkSize(int chunkSize) { this.chunkSize = chunkSize; }

    public int getSkipLimit() { return skipLimit; }
    public void setSkipLimit(int skipLimit) { this.skipLimit = skipLimit; }

    public String getIdentity() { return identity; }
    public void setIdentity(String identity) { this.identity = identity; }
}
