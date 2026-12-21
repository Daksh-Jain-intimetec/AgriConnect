package com.agriconnect.queue.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Insert-only mapping; status changes go through the conditional update in {@link QueueEntryJpaRepository}. */
@Entity
@Table(name = "queue_entries")
public class QueueEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, updatable = false)
    private Long bookingId;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "queue_date", nullable = false, updatable = false)
    private LocalDate queueDate;

    @Column(name = "queue_number", nullable = false, updatable = false)
    private int queueNumber;

    @Column(nullable = false, updatable = false)
    private String status;

    @Column(name = "checked_in_by", nullable = false, updatable = false)
    private Long checkedInBy;

    @Column(name = "checked_in_at", nullable = false, updatable = false)
    private LocalDateTime checkedInAt;

    @Column(name = "called_at", updatable = false)
    private LocalDateTime calledAt;

    @Column(name = "called_by", updatable = false)
    private Long calledBy;

    @Column(name = "service_started_at", updatable = false)
    private LocalDateTime serviceStartedAt;

    @Column(name = "completed_at", updatable = false)
    private LocalDateTime completedAt;

    @Column(name = "no_show_reason", updatable = false)
    private String noShowReason;

    @Column(nullable = false, updatable = false)
    private long version;

    protected QueueEntryEntity() {
    }

    public QueueEntryEntity(Long bookingId, Long centreId, LocalDate queueDate, int queueNumber, String status,
                            Long checkedInBy, LocalDateTime checkedInAt) {
        this.bookingId = bookingId;
        this.centreId = centreId;
        this.queueDate = queueDate;
        this.queueNumber = queueNumber;
        this.status = status;
        this.checkedInBy = checkedInBy;
        this.checkedInAt = checkedInAt;
    }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public Long getCentreId() { return centreId; }
    public LocalDate getQueueDate() { return queueDate; }
    public int getQueueNumber() { return queueNumber; }
    public String getStatus() { return status; }
    public Long getCheckedInBy() { return checkedInBy; }
    public LocalDateTime getCheckedInAt() { return checkedInAt; }
    public LocalDateTime getCalledAt() { return calledAt; }
    public Long getCalledBy() { return calledBy; }
    public LocalDateTime getServiceStartedAt() { return serviceStartedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public String getNoShowReason() { return noShowReason; }
}
