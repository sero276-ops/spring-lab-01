package kz.iitu.springlab.bank;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Audit record written by the inner method in the propagation experiment (Task B).
 * Table "audit_log" is created by V3__create_audit_log.sql.
 */
@Entity
@Table(name = "audit_log")
public class AuditRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String action;

    @Column(nullable = false, length = 20)
    private String propagation;

    @Column(length = 255)
    private String details;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AuditRecord() {
        // required by JPA
    }

    public AuditRecord(String action, String propagation, String details) {
        this.action = action;
        this.propagation = propagation;
        this.details = details;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getAction() {
        return action;
    }

    public String getPropagation() {
        return propagation;
    }

    public String getDetails() {
        return details;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "AuditRecord{id=" + id + ", action=" + action + ", propagation=" + propagation
                + ", details=" + details + "}";
    }
}
