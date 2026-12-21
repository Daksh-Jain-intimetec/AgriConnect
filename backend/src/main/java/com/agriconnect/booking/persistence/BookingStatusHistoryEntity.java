package com.agriconnect.booking.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Append-only. */
@Entity
@Table(name = "booking_status_history")
public class BookingStatusHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, updatable = false)
    private Long bookingId;

    @Column(name = "from_status", updatable = false)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, updatable = false)
    private String toStatus;

    @Column(name = "actor_id", nullable = false, updatable = false)
    private Long actorId;

    @Column(updatable = false, length = 300)
    private String reason;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected BookingStatusHistoryEntity() {
    }

    public BookingStatusHistoryEntity(Long bookingId, String fromStatus, String toStatus, Long actorId, String reason,
                                      LocalDateTime changedAt) {
        this.bookingId = bookingId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.actorId = actorId;
        this.reason = reason;
        this.changedAt = changedAt;
    }

    public String getFromStatus() { return fromStatus; }
    public String getToStatus() { return toStatus; }
    public Long getActorId() { return actorId; }
    public String getReason() { return reason; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
