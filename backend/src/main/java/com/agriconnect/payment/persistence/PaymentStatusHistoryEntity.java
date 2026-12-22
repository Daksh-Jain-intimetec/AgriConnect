package com.agriconnect.payment.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Payment history is append-only. */
@Entity
@Table(name = "payment_status_history")
public class PaymentStatusHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false, updatable = false)
    private Long paymentId;

    @Column(name = "from_status", updatable = false, length = 20)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, updatable = false, length = 20)
    private String toStatus;

    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 64)
    private String idempotencyKey;

    @Column(name = "actor_id", nullable = false, updatable = false)
    private Long actorId;

    @Column(updatable = false, length = 300)
    private String note;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected PaymentStatusHistoryEntity() {
    }

    public PaymentStatusHistoryEntity(Long paymentId, String fromStatus, String toStatus, String idempotencyKey,
                                      Long actorId, String note, LocalDateTime changedAt) {
        this.paymentId = paymentId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.idempotencyKey = idempotencyKey;
        this.actorId = actorId;
        this.note = note;
        this.changedAt = changedAt;
    }

    public Long getId() { return id; }
    public Long getPaymentId() { return paymentId; }
    public String getFromStatus() { return fromStatus; }
    public String getToStatus() { return toStatus; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Long getActorId() { return actorId; }
    public String getNote() { return note; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
