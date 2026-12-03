package com.example.autoservice.entity;

import com.example.autoservice.audit.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.envers.Audited;

// Лаба №11: механік автосервісу (третя сутність з audit-полями та історією).
@Entity
@Table(name = "mechanics")
@Audited
public class Mechanic extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(length = 100)
    private String specialization;

    @Column(nullable = false)
    private boolean active = true;

    protected Mechanic() {
    }

    public Mechanic(String fullName, String specialization, boolean active) {
        this.fullName = fullName;
        this.specialization = specialization;
        this.active = active;
    }

    public Long getId() { return id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
