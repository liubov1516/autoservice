package com.example.autoservice.audit;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

// Лаба №11: спільні audit-поля для всіх трьох сутностей (RepairOrder, SparePart, Mechanic).
//
// Envers: createdAt/createdBy потрапляють в історію; updatedAt/updatedBy - ні (@NotAudited): "хто і коли змінив"
// для кожної версії вже записано в самій ревізії (таблиця revinfo: час і користувач), тож копія в *_aud
// лише дублювала б ці дані й додавала зміну "на порожньому місці" при кожному оновленні.
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Audited
public abstract class AuditableEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @CreatedBy
    @Column(name = "created_by", length = 100, updatable = false)
    private String createdBy;

    @LastModifiedDate
    @NotAudited
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @LastModifiedBy
    @NotAudited
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    // запасний варіант, якщо auditing не підключено (наприклад, у вузьких тестах): createdAt не лишається null
    @PrePersist
    void ensureCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return createdBy; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public String getUpdatedBy() { return updatedBy; }
}
