package com.agriconnect.payment.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Inserted once; status changes go through the conditional UPDATE in {@link PaymentJpaRepository}. */
@Entity
@Table(name = "payments")
public class PaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "procurement_id", nullable = false, updatable = false)
    private Long procurementId;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "farmer_id", nullable = false, updatable = false)
    private Long farmerId;

    @Column(nullable = false, updatable = false, length = 30)
    private String reference;

    @Column(nullable = false, updatable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false, length = 20)
    private String status;

    @Column(name = "attempt_count", nullable = false, updatable = false)
    private int attemptCount;

    @Column(name = "transaction_ref", updatable = false, length = 40)
    private String transactionRef;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(name = "completed_at", updatable = false)
    private LocalDateTime completedAt;

    @Column(nullable = false, updatable = false)
    private long version;

    protected PaymentEntity() {
    }

    public PaymentEntity(Long procurementId, Long centreId, Long farmerId, String reference, BigDecimal amount,
                         String status, LocalDateTime createdAt) {
        this.procurementId = procurementId;
        this.centreId = centreId;
        this.farmerId = farmerId;
        this.reference = reference;
        this.amount = amount;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getProcurementId() { return procurementId; }
    public Long getCentreId() { return centreId; }
    public Long getFarmerId() { return farmerId; }
    public String getReference() { return reference; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getTransactionRef() { return transactionRef; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}
