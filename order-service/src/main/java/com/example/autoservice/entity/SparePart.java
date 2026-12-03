package com.example.autoservice.entity;

import com.example.autoservice.audit.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

// Лаба №11: запчастина (довідник). Створюється й оновлюється CSV-імпортом (за унікальним sku) або вручну через API.
@Entity
@Table(name = "spare_parts")
@Audited
public class SparePart extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String sku;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int quantity;

    protected SparePart() {
    }

    public SparePart(String sku, String name, BigDecimal price, int quantity) {
        this.sku = sku;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
    }

    // true, якщо бізнес-дані збігаються (ціни порівнюємо через compareTo: 8.0 і 8.00 - це одне й те саме)
    public boolean hasSameData(String name, BigDecimal price, int quantity) {
        return this.name.equals(name) && this.price.compareTo(price) == 0 && this.quantity == quantity;
    }

    public Long getId() { return id; }

    public String getSku() { return sku; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
