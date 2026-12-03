package com.example.autoservice.report;

import java.util.List;

// DTO для адміністративного PDF-звіту зі списком замовлень
public final class OrdersReportView {

    public static final class Row {
        public final long id;
        public final String clientName;
        public final String carModel;
        public final String plateNumber;
        public final String status;
        public final String createdAt;
        public final String price;

        public Row(long id, String clientName, String carModel, String plateNumber,
                   String status, String createdAt, String price) {
            this.id = id;
            this.clientName = clientName;
            this.carModel = carModel;
            this.plateNumber = plateNumber;
            this.status = status;
            this.createdAt = createdAt;
            this.price = price;
        }
    }

    public final String title;
    public final String generatedAt;
    public final String zone;
    public final String filter;
    public final int rowCount;
    public final String totalAmount;
    public final List<Row> rows;

    public OrdersReportView(String title, String generatedAt, String zone, String filter,
                            int rowCount, String totalAmount, List<Row> rows) {
        this.title = title;
        this.generatedAt = generatedAt;
        this.zone = zone;
        this.filter = filter;
        this.rowCount = rowCount;
        this.totalAmount = totalAmount;
        this.rows = rows;
    }
}
