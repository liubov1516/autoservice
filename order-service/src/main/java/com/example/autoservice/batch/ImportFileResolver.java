package com.example.autoservice.batch;

import org.springframework.stereotype.Component;

import org.springframework.beans.factory.annotation.Autowired;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

// Захист імені файлу від path traversal. Клієнт передає лише ІМ'Я файлу, а не шлях, і файл береться
// тільки з каталогу parts-import.directory. Перевірки (кожна окремо відхиляє запит):
//  1) ім'я - лише літери/цифри та . _ - пробіл (жодних / \ : .. NUL і керівних символів);
//  2) розширення .csv;
//  3) нормалізований шлях лишається всередині каталогу імпорту;
//  4) після розкриття символічних посилань (toRealPath) файл усе ще всередині каталогу;
//  5) це звичайний файл.
@Component
public class ImportFileResolver {

    private static final Pattern SAFE_NAME = Pattern.compile("[\\p{L}\\p{N}._ -]{1,100}");

    private final Path baseDir;

    @Autowired
    public ImportFileResolver(PartsImportProperties properties) {
        this(Path.of(properties.getDirectory()));
    }

    public ImportFileResolver(Path baseDir) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
    }

    public Path resolve(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new InvalidImportFileException("Ім'я файлу не задано");
        }
        String name = fileName.trim();
        if (name.contains("..") || !SAFE_NAME.matcher(name).matches()) {
            throw new InvalidImportFileException(
                    "Некоректне ім'я файлу: дозволені лише літери, цифри та символи . _ - (без шляху)");
        }
        if (!name.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new InvalidImportFileException("Дозволені лише файли з розширенням .csv");
        }
        Path candidate = baseDir.resolve(name).normalize();
        if (!candidate.startsWith(baseDir)) {
            throw new InvalidImportFileException("Файл поза каталогом імпорту");
        }
        if (!Files.exists(candidate)) {
            throw new ImportFileNotFoundException(name);
        }
        try {
            Path real = candidate.toRealPath();                  // розкриває символічні посилання
            if (!real.startsWith(baseDir.toRealPath())) {
                throw new InvalidImportFileException("Файл поза каталогом імпорту");
            }
            if (!Files.isRegularFile(real)) {
                throw new InvalidImportFileException("Це не звичайний файл");
            }
            return real;
        } catch (IOException e) {
            throw new ImportFileNotFoundException(name);
        }
    }

    // SHA-256 вмісту: файл із тим самим іменем, але іншим вмістом - це інший імпорт, а той самий вміст - повторний
    public String sha256(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Не вдалося обчислити контрольну суму файлу", e);
        }
    }
}
