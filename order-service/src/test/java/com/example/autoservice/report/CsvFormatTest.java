package com.example.autoservice.report;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CsvFormatTest {

    @Test
    void plainTextIsUnchanged() {
        assertThat(CsvFormat.text("Іваненко")).isEqualTo("Іваненко");
    }

    @Test
    void delimiterQuotesAndNewlinesAreQuoted() {
        assertThat(CsvFormat.text("a;b")).isEqualTo("\"a;b\"");
        assertThat(CsvFormat.text("він сказав \"так\"")).isEqualTo("\"він сказав \"\"так\"\"\"");
        assertThat(CsvFormat.text("рядок1\nрядок2")).isEqualTo("\"рядок1\nрядок2\"");
    }

    @Test
    void formulaPrefixIsNeutralized() {
        assertThat(CsvFormat.text("=SUM(A1:A9)")).isEqualTo("'=SUM(A1:A9)");
        assertThat(CsvFormat.text("@cmd")).isEqualTo("'@cmd");
    }

    @Test
    void nullBecomesEmpty() {
        assertThat(CsvFormat.text(null)).isEmpty();
    }
}
