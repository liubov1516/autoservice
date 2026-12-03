package com.example.autoservice.batch;

import com.example.autoservice.entity.SparePart;
import com.example.autoservice.repository.SparePartRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

// Processor імпорту запчастин:
//  1) перевіряє правила - порушення => InvalidPartRowException (рядок пропускається, див. skip у кроці);
//  2) нового sku => створює запчастину; наявну з іншими даними => оновлює; без змін => повертає null (фільтр).
// @StepScope: свій екземпляр на кожен запуск кроку (пам'ятає sku, уже зустрінуті у цьому файлі).
@Component
@StepScope
public class PartImportProcessor implements ItemProcessor<PartCsvRow, SparePart> {

    private static final Pattern SKU = Pattern.compile("[A-Z0-9][A-Z0-9._-]{1,29}");
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_INTEGER_DIGITS = 8;   // NUMERIC(10,2)
    private static final int MAX_PRICE_SCALE = 2;

    private final SparePartRepository repository;
    // sku -> номер рядка, де його вперше зустріли (для виявлення дублів усередині одного файлу)
    private final Map<String, Integer> seenSkus = new HashMap<>();

    public PartImportProcessor(SparePartRepository repository) {
        this.repository = repository;
    }

    @Override
    public SparePart process(PartCsvRow row) {
        String sku = validateSku(row);
        String name = validateName(row);
        BigDecimal price = validatePrice(row);
        int quantity = validateQuantity(row);

        // Обробка рядка може виконатися повторно (відкат chunk після skip) - тому порівнюємо номер рядка
        Integer firstLine = seenSkus.putIfAbsent(sku, row.lineNumber());
        if (firstLine != null && firstLine.intValue() != row.lineNumber()) {
            throw new InvalidPartRowException(row.lineNumber(),
                    "дублікат sku '" + sku + "' (уже було в рядку " + firstLine + ")");
        }

        SparePart existing = repository.findBySku(sku).orElse(null);
        if (existing == null) {
            return new SparePart(sku, name, price, quantity);              // новий запис
        }
        if (existing.hasSameData(name, price, quantity)) {
            return null;                                                    // без змін - відфільтровано
        }
        existing.setName(name);                                             // оновлення наявного
        existing.setPrice(price);
        existing.setQuantity(quantity);
        return existing;
    }

    private static String validateSku(PartCsvRow row) {
        String sku = row.sku() == null ? "" : row.sku().trim().toUpperCase(Locale.ROOT);
        if (sku.isEmpty()) {
            throw invalid(row, "sku порожній");
        }
        if (!SKU.matcher(sku).matches()) {
            throw invalid(row, "некоректний sku '" + sku + "' (2-30 символів: літери, цифри, . _ -)");
        }
        return sku;
    }

    private static String validateName(PartCsvRow row) {
        String name = row.name() == null ? "" : row.name().trim();
        if (name.isEmpty()) {
            throw invalid(row, "назва порожня");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw invalid(row, "назва задовга (максимум " + MAX_NAME_LENGTH + " символів)");
        }
        return name;
    }

    private static BigDecimal validatePrice(PartCsvRow row) {
        String text = row.price() == null ? "" : row.price().trim();
        BigDecimal price;
        try {
            price = new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw invalid(row, "ціна '" + text + "' не є числом");
        }
        if (price.signum() < 0) {
            throw invalid(row, "ціна не може бути від'ємною");
        }
        if (price.scale() > MAX_PRICE_SCALE) {
            throw invalid(row, "ціна має більше ніж " + MAX_PRICE_SCALE + " знаки після коми");
        }
        if (price.precision() - price.scale() > MAX_INTEGER_DIGITS) {
            throw invalid(row, "ціна занадто велика");
        }
        return price;
    }

    private static int validateQuantity(PartCsvRow row) {
        String text = row.quantity() == null ? "" : row.quantity().trim();
        int quantity;
        try {
            quantity = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw invalid(row, "кількість '" + text + "' не є цілим числом");
        }
        if (quantity < 0) {
            throw invalid(row, "кількість не може бути від'ємною");
        }
        return quantity;
    }

    private static InvalidPartRowException invalid(PartCsvRow row, String reason) {
        return new InvalidPartRowException(row.lineNumber(), reason);
    }
}
