package com.example.autoservice.batch;

import org.springframework.batch.item.file.LineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.item.file.transform.FieldSet;

// Розбирає рядок CSV на поля й запам'ятовує НОМЕР РЯДКА (reader передає його в mapLine) - для логів skip.
// Невірна кількість полів -> IncorrectTokenCountException -> reader обгортає у FlatFileParseException (skippable).
public class PartCsvLineMapper implements LineMapper<PartCsvRow> {

    private final DelimitedLineTokenizer tokenizer;

    public PartCsvLineMapper() {
        tokenizer = new DelimitedLineTokenizer(DelimitedLineTokenizer.DELIMITER_COMMA);
        tokenizer.setNames("sku", "name", "price", "quantity");
    }

    @Override
    public PartCsvRow mapLine(String line, int lineNumber) {
        FieldSet fields = tokenizer.tokenize(line);
        return new PartCsvRow(lineNumber,
                fields.readString("sku"),
                fields.readString("name"),
                fields.readString("price"),
                fields.readString("quantity"));
    }
}
