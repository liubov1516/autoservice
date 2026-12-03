package com.example.autoservice.report;

// Рядок таблиці документа. Усе вже відформатоване в Java; шаблон лише виводить значення.
public final class DocumentLine {
    public final int no;
    public final String title;
    public final String quantity;
    public final String unitPrice;
    public final String amount;

    public DocumentLine(int no, String title, String quantity, String unitPrice, String amount) {
        this.no = no;
        this.title = title;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.amount = amount;
    }
}
