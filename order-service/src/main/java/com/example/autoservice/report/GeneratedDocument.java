package com.example.autoservice.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

// Збережений PDF для ідемпотентного експорту (таблиця generated_documents, міграція 004)
@Entity
@Table(name = "generated_documents")
public class GeneratedDocument {

    @Id
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "doc_type", nullable = false, length = 30)
    private String docType;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false)
    private byte[] content;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected GeneratedDocument() {
    }

    public GeneratedDocument(UUID id, String idempotencyKey, String docType, Long orderId,
                             String sha256, byte[] content, LocalDateTime createdAt) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.docType = docType;
        this.orderId = orderId;
        this.sha256 = sha256;
        this.content = content;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getDocType() { return docType; }
    public Long getOrderId() { return orderId; }
    public String getSha256() { return sha256; }
    public byte[] getContent() { return content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
