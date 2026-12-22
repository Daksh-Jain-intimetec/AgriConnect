package com.agriconnect.procurement.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Inserted once; the decision (approve or decline) is written by a conditional UPDATE in
 * {@link ProcurementJpaRepository}, so no column here is updatable through the entity.
 */
@Entity
@Table(name = "procurements")
public class ProcurementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, updatable = false)
    private Long bookingId;

    @Column(name = "inspection_id", nullable = false, updatable = false)
    private Long inspectionId;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(name = "farmer_id", nullable = false, updatable = false)
    private Long farmerId;

    @Column(name = "procurement_date", nullable = false, updatable = false)
    private LocalDate procurementDate;

    @Column(name = "accepted_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal acceptedQty;

    @Column(name = "approved_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal approvedQty;

    @Column(name = "rate_per_unit", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal ratePerUnit;

    @Column(name = "rate_config_id", nullable = false, updatable = false)
    private Long rateConfigId;

    @Column(name = "gross_amount", nullable = false, updatable = false, precision = 14, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "deduction_amount", nullable = false, updatable = false, precision = 14, scale = 2)
    private BigDecimal deductionAmount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "deduction_detail", updatable = false)
    private String deductionDetail;

    @Column(name = "net_amount", nullable = false, updatable = false, precision = 14, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "adjustment_reason", updatable = false, length = 300)
    private String adjustmentReason;

    @Column(nullable = false, updatable = false, length = 20)
    private String status;

    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;

    @Column(name = "approved_by", updatable = false)
    private Long approvedBy;

    @Column(name = "approved_at", updatable = false)
    private LocalDateTime approvedAt;

    @Column(name = "decision_reason", updatable = false, length = 300)
    private String decisionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false, updatable = false)
    private long version;

    protected ProcurementEntity() {
    }

    @SuppressWarnings("java:S107")
    public ProcurementEntity(Long bookingId, Long inspectionId, Long centreId, Long cropId, Long farmerId,
                             LocalDate procurementDate, BigDecimal acceptedQty, BigDecimal approvedQty,
                             BigDecimal ratePerUnit, Long rateConfigId, BigDecimal grossAmount,
                             BigDecimal deductionAmount, String deductionDetail, BigDecimal netAmount,
                             String adjustmentReason, String status, Long createdBy, LocalDateTime createdAt) {
        this.bookingId = bookingId;
        this.inspectionId = inspectionId;
        this.centreId = centreId;
        this.cropId = cropId;
        this.farmerId = farmerId;
        this.procurementDate = procurementDate;
        this.acceptedQty = acceptedQty;
        this.approvedQty = approvedQty;
        this.ratePerUnit = ratePerUnit;
        this.rateConfigId = rateConfigId;
        this.grossAmount = grossAmount;
        this.deductionAmount = deductionAmount;
        this.deductionDetail = deductionDetail;
        this.netAmount = netAmount;
        this.adjustmentReason = adjustmentReason;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public Long getInspectionId() { return inspectionId; }
    public Long getCentreId() { return centreId; }
    public Long getCropId() { return cropId; }
    public Long getFarmerId() { return farmerId; }
    public LocalDate getProcurementDate() { return procurementDate; }
    public BigDecimal getAcceptedQty() { return acceptedQty; }
    public BigDecimal getApprovedQty() { return approvedQty; }
    public BigDecimal getRatePerUnit() { return ratePerUnit; }
    public Long getRateConfigId() { return rateConfigId; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public BigDecimal getDeductionAmount() { return deductionAmount; }
    public String getDeductionDetail() { return deductionDetail; }
    public BigDecimal getNetAmount() { return netAmount; }
    public String getAdjustmentReason() { return adjustmentReason; }
    public String getStatus() { return status; }
    public Long getCreatedBy() { return createdBy; }
    public Long getApprovedBy() { return approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public String getDecisionReason() { return decisionReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
