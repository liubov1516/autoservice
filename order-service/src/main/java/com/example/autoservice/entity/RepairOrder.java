package com.example.autoservice.entity;

import com.example.autoservice.audit.AuditableEntity;
import com.example.autoservice.common.dto.OrderStatus;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Entity: відповідає таблиці repair_orders, яку створює Liquibase.
// Лаба №11: audit-поля (createdAt/By, updatedAt/By) успадковані з AuditableEntity; історія - Hibernate Envers.
@Entity
@Table(name = "repair_orders")
@Audited
public class RepairOrder extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_name", nullable = false)
    private String clientName;

    @Column(name = "car_model", nullable = false)
    private String carModel;

    @Column(name = "plate_number", nullable = false)
    private String plateNumber;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    private BigDecimal price;

    // коли надіслано лист-підтвердження (null = ще не надсилали) - для завдання Quartz
    @Column(name = "confirmation_sent_at")
    private LocalDateTime confirmationSentAt;

    // коли востаннє надсилали нагадування - для завдання Quartz.
    // @NotAudited: це ТЕХНІЧНЕ поле, яке автоматично оновлює завдання Quartz щоразу, коли надсилає нагадування.
    // Бізнес-змісту в такій зміні немає (замовлення для клієнта лишається тим самим), а в історії вона
    // породжувала б безліч порожніх ревізій і ховала б справжні правки (статус, ціна, опис).
    @NotAudited
    @Column(name = "last_reminder_at")
    private LocalDateTime lastReminderAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getCarModel() { return carModel; }
    public void setCarModel(String carModel) { this.carModel = carModel; }

    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public LocalDateTime getConfirmationSentAt() { return confirmationSentAt; }
    public void setConfirmationSentAt(LocalDateTime confirmationSentAt) { this.confirmationSentAt = confirmationSentAt; }

    public LocalDateTime getLastReminderAt() { return lastReminderAt; }
    public void setLastReminderAt(LocalDateTime lastReminderAt) { this.lastReminderAt = lastReminderAt; }
}
