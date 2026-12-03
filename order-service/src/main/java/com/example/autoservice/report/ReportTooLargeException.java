package com.example.autoservice.report;

// Записів більше за ліміт report.max-rows - PDF не формуємо, повертаємо 422 із поясненням.
public class ReportTooLargeException extends RuntimeException {
    public ReportTooLargeException(long count, int limit) {
        super("У звіті " + count + " записів, а ліміт для PDF - " + limit
                + ". Звузьте вибірку (параметр status) або скористайтеся CSV-експортом: /api/admin/reports/orders.csv");
    }
}
