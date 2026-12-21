package com.agriconnect.inspection.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Inspections are never edited once recorded. */
@Entity
@Table(name = "inspections")
public class InspectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, updatable = false)
    private Long bookingId;

    @Column(name = "attempt_number", nullable = false, updatable = false)
    private int attemptNumber;

    @Column(name = "actual_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal actualQty;

    @Column(name = "accepted_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal acceptedQty;

    @Column(name = "moisture_percent", updatable = false, precision = 5, scale = 2)
    private BigDecimal moisturePercent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "quality_observations", updatable = false)
    private String qualityObservations;

    @Column(updatable = false, length = 20)
    private String grade;

    @Column(nullable = false, updatable = false, length = 25)
    private String decision;

    @Column(updatable = false, length = 500)
    private String remarks;

    @Column(name = "officer_id", nullable = false, updatable = false)
    private Long officerId;

    @Column(name = "inspected_at", nullable = false, updatable = false)
    private LocalDateTime inspectedAt;

    protected InspectionEntity() {
    }

    public InspectionEntity(Long bookingId, int attemptNumber, BigDecimal actualQty, BigDecimal acceptedQty,
                            BigDecimal moisturePercent, String qualityObservations, String grade, String decision,
                            String remarks, Long officerId, LocalDateTime inspectedAt) {
        this.bookingId = bookingId;
        this.attemptNumber = attemptNumber;
        this.actualQty = actualQty;
        this.acceptedQty = acceptedQty;
        this.moisturePercent = moisturePercent;
        this.qualityObservations = qualityObservations;
        this.grade = grade;
        this.decision = decision;
        this.remarks = remarks;
        this.officerId = officerId;
        this.inspectedAt = inspectedAt;
    }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public int getAttemptNumber() { return attemptNumber; }
    public BigDecimal getActualQty() { return actualQty; }
    public BigDecimal getAcceptedQty() { return acceptedQty; }
    public BigDecimal getMoisturePercent() { return moisturePercent; }
    public String getQualityObservations() { return qualityObservations; }
    public String getGrade() { return grade; }
    public String getDecision() { return decision; }
    public String getRemarks() { return remarks; }
    public Long getOfficerId() { return officerId; }
    public LocalDateTime getInspectedAt() { return inspectedAt; }
}
