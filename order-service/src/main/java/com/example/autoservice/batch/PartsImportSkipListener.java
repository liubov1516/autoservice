package com.example.autoservice.batch;

import com.example.autoservice.entity.SparePart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;

// Кожен пропущений рядок логується з НОМЕРОМ РЯДКА та ПРИЧИНОЮ.
@Component
public class PartsImportSkipListener implements SkipListener<PartCsvRow, SparePart> {

    private static final Logger log = LoggerFactory.getLogger(PartsImportSkipListener.class);

    // помилка читання/розбору (наприклад, не та кількість полів)
    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            log.warn("Імпорт: пропущено рядок {} - {} (вміст: '{}')", e.getLineNumber(), cause.getMessage(), e.getInput());
        } else {
            log.warn("Імпорт: пропущено запис під час читання - {}", t.toString());
        }
    }

    // порушено правило валідації у processor
    @Override
    public void onSkipInProcess(PartCsvRow item, Throwable t) {
        int line = t instanceof InvalidPartRowException e ? e.getLineNumber() : item.lineNumber();
        log.warn("Імпорт: пропущено рядок {} - {}", line, t.getMessage());
    }

    @Override
    public void onSkipInWrite(SparePart item, Throwable t) {
        log.warn("Імпорт: пропущено запис sku={} під час збереження - {}", item.getSku(), t.toString());
    }
}
