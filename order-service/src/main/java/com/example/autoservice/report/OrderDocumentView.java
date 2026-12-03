package com.example.autoservice.report;

import java.util.List;

// DTO для друку рахунка/акта (шаблон не бачить entity). Дати, зона, знижка й підсумки пораховані в Java.
public final class OrderDocumentView {
    public final String number;
    public final String title;
    public final String issuedAt;
    public final String zone;
    public final String clientName;
    public final String carModel;
    public final String plateNumber;
    public final String status;
    public final String createdAt;
    public final List<DocumentLine> lines;
    public final String subtotal;
    public final boolean hasDiscount;
    public final String discountLabel;
    public final String discount;
    public final String vatLabel;
    public final String vat;
    public final String total;

    public OrderDocumentView(String number, String title, String issuedAt, String zone, String clientName,
                             String carModel, String plateNumber, String status, String createdAt,
                             List<DocumentLine> lines, String subtotal, boolean hasDiscount,
                             String discountLabel, String discount, String vatLabel, String vat, String total) {
        this.number = number;
        this.title = title;
        this.issuedAt = issuedAt;
        this.zone = zone;
        this.clientName = clientName;
        this.carModel = carModel;
        this.plateNumber = plateNumber;
        this.status = status;
        this.createdAt = createdAt;
        this.lines = lines;
        this.subtotal = subtotal;
        this.hasDiscount = hasDiscount;
        this.discountLabel = discountLabel;
        this.discount = discount;
        this.vatLabel = vatLabel;
        this.vat = vat;
        this.total = total;
    }
}
