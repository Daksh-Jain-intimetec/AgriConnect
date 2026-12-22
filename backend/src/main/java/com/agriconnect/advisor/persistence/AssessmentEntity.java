package com.agriconnect.advisor.persistence;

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

/** Assessments are never edited; only booking_id is set, once, by a conditional update. */
@Entity
@Table(name = "readiness_assessments")
public class AssessmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "farmer_id", nullable = false, updatable = false)
    private Long farmerId;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(name = "rule_set_id", nullable = false, updatable = false)
    private Long ruleSetId;

    @Column(name = "moisture_percent", nullable = false, updatable = false, precision = 5, scale = 2)
    private BigDecimal moisturePercent;

    @Column(name = "days_since_harvest", nullable = false, updatable = false)
    private int daysSinceHarvest;

    @Column(name = "storage_condition", nullable = false, updatable = false, length = 30)
    private String storageCondition;

    @Column(name = "moisture_band", nullable = false, updatable = false, length = 20)
    private String moistureBand;

    @Column(name = "declared_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal declaredQty;

    @Column(nullable = false, updatable = false)
    private int score;

    @Column(nullable = false, updatable = false, length = 20)
    private String band;

    @Column(name = "low_confidence", nullable = false, updatable = false)
    private boolean lowConfidence;

    @Column(name = "evidence_samples", nullable = false, updatable = false)
    private int evidenceSamples;

    @Column(name = "evidence_lower_bound", nullable = false, updatable = false, precision = 6, scale = 4)
    private BigDecimal evidenceLowerBound;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "factor_breakdown", nullable = false, updatable = false)
    private String factorBreakdown;

    @Column(name = "booking_id", updatable = false)
    private Long bookingId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected AssessmentEntity() {
    }

    @SuppressWarnings("java:S107")
    public AssessmentEntity(Long farmerId, Long centreId, Long cropId, Long ruleSetId, BigDecimal moisturePercent,
                            int daysSinceHarvest, String storageCondition, String moistureBand, BigDecimal declaredQty,
                            int score, String band, boolean lowConfidence, int evidenceSamples,
                            BigDecimal evidenceLowerBound, String factorBreakdown, LocalDateTime createdAt) {
        this.farmerId = farmerId;
        this.centreId = centreId;
        this.cropId = cropId;
        this.ruleSetId = ruleSetId;
        this.moisturePercent = moisturePercent;
        this.daysSinceHarvest = daysSinceHarvest;
        this.storageCondition = storageCondition;
        this.moistureBand = moistureBand;
        this.declaredQty = declaredQty;
        this.score = score;
        this.band = band;
        this.lowConfidence = lowConfidence;
        this.evidenceSamples = evidenceSamples;
        this.evidenceLowerBound = evidenceLowerBound;
        this.factorBreakdown = factorBreakdown;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getFarmerId() { return farmerId; }
    public Long getCentreId() { return centreId; }
    public Long getCropId() { return cropId; }
    public Long getRuleSetId() { return ruleSetId; }
    public BigDecimal getMoisturePercent() { return moisturePercent; }
    public int getDaysSinceHarvest() { return daysSinceHarvest; }
    public String getStorageCondition() { return storageCondition; }
    public String getMoistureBand() { return moistureBand; }
    public BigDecimal getDeclaredQty() { return declaredQty; }
    public int getScore() { return score; }
    public String getBand() { return band; }
    public boolean isLowConfidence() { return lowConfidence; }
    public int getEvidenceSamples() { return evidenceSamples; }
    public BigDecimal getEvidenceLowerBound() { return evidenceLowerBound; }
    public String getFactorBreakdown() { return factorBreakdown; }
    public Long getBookingId() { return bookingId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
