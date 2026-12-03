package com.example.autoservice.report;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

// Шрифт для кирилиці вбудовується в PDF. Наявність і придатність файлів перевіряється під час СТАРТУ:
// якщо шрифту немає або він пошкоджений, застосунок не стартує (а не віддає PDF з "квадратиками").
@Component
public class ReportFonts {

    private static final Logger log = LoggerFactory.getLogger(ReportFonts.class);

    private final String family;
    private final byte[] regular;
    private final byte[] bold;

    public ReportFonts(ReportProperties props) {
        this.family = props.fonts().family();
        this.regular = loadAndCheck(props.fonts().regular());
        this.bold = loadAndCheck(props.fonts().bold());
        log.info("Шрифти для PDF перевірено: {} ({} і {})", family, props.fonts().regular(), props.fonts().bold());
    }

    private static byte[] loadAndCheck(String path) {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("Шрифт для PDF не знайдено в classpath: " + path
                    + ". Додайте TTF з кирилицею (напр. DejaVu Sans) або виправте report.fonts у application.yml");
        }
        byte[] data;
        try (InputStream in = resource.getInputStream()) {
            data = in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося прочитати шрифт " + path, e);
        }
        // справжній TrueType починається з 00 01 00 00 або "true"; OpenType - з "OTTO"
        boolean magicOk = data.length > 1024 && (
                (data[0] == 0 && data[1] == 1 && data[2] == 0 && data[3] == 0)
                        || (data[0] == 't' && data[1] == 'r' && data[2] == 'u' && data[3] == 'e')
                        || (data[0] == 'O' && data[1] == 'T' && data[2] == 'T' && data[3] == 'O'));
        if (!magicOk) {
            throw new IllegalStateException("Файл " + path + " не схожий на TrueType/OpenType шрифт");
        }
        try (PDDocument doc = new PDDocument()) {
            PDType0Font.load(doc, new ByteArrayInputStream(data), true);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Шрифт " + path + " не вдалося завантажити в PDF", e);
        }
        return data;
    }

    public String family() {
        return family;
    }

    public InputStream regularStream() {
        return new ByteArrayInputStream(regular);
    }

    public InputStream boldStream() {
        return new ByteArrayInputStream(bold);
    }
}
