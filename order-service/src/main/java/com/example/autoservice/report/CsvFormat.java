package com.example.autoservice.report;

// Екранування CSV: роздільник ';' (так CSV відкривається в українському Excel), лапки, переноси рядків,
// а також захист від CSV-ін'єкції: текст, що починається з = + - @, Excel сприйняв би як формулу.
final class CsvFormat {

    static final char DELIMITER = ';';

    private CsvFormat() {
    }

    static String text(String value) {
        if (value == null) {
            return "";
        }
        String s = value;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return quote(s);
    }

    static String quote(String s) {
        boolean needsQuotes = s.indexOf(DELIMITER) >= 0 || s.indexOf('"') >= 0
                || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0;
        return needsQuotes ? '"' + s.replace("\"", "\"\"") + '"' : s;
    }
}
