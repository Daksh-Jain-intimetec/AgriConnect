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

/** Rule-set versions are never edited; only the active flag changes, through native updates. */
@Entity
@Table(name = "readiness_rule_sets")
public class RuleSetEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @Column(name = "moisture_min", nullable = false, updatable = false, precision = 5, scale = 2)
    private BigDecimal moistureMin;

    @Column(name = "moisture_max", nullable = false, updatable = false, precision = 5, scale = 2)
    private BigDecimal moistureMax;

    @Column(name = "moisture_zero_limit", nullable = false, updatable = false, precision = 5, scale = 2)
    private BigDecimal moistureZeroLimit;

    @Column(name = "fresh_days", nullable = false, updatable = false)
    private int freshDays;

    @Column(name = "stale_days", nullable = false, updatable = false)
    private int staleDays;

    @Column(name = "max_days_since_harvest", nullable = false, updatable = false)
    private int maxDaysSinceHarvest;

    @Column(name = "weight_moisture", nullable = false, updatable = false)
    private int weightMoisture;

    @Column(name = "weight_freshness", nullable = false, updatable = false)
    private int weightFreshness;

    @Column(name = "weight_storage", nullable = false, updatable = false)
    private int weightStorage;

    @Column(name = "weight_evidence", nullable = false, updatable = false)
    private int weightEvidence;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "storage_mapping", nullable = false, updatable = false)
    private String storageMapping;

    @Column(name = "min_evidence_samples", nullable = false, updatable = false)
    private int minEvidenceSamples;

    @Column(name = "likely_threshold", nullable = false, updatable = false)
    private int likelyThreshold;

    @Column(name = "unlikely_threshold", nullable = false, updatable = false)
    private int unlikelyThreshold;

    @Column(name = "wait_medium_minutes", nullable = false, updatable = false)
    private int waitMediumMinutes;

    @Column(name = "wait_high_minutes", nullable = false, updatable = false)
    private int waitHighMinutes;

    @Column(name = "penalty_medium", nullable = false, updatable = false, precision = 4, scale = 2)
    private BigDecimal penaltyMedium;

    @Column(name = "penalty_high", nullable = false, updatable = false, precision = 4, scale = 2)
    private BigDecimal penaltyHigh;

    @Column(updatable = false, length = 300)
    private String notes;

    @Column(nullable = false, updatable = false)
    private boolean active;

    @Column(name = "activated_at", updatable = false)
    private LocalDateTime activatedAt;

    @Column(name = "created_by", updatable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected RuleSetEntity() {
    }

    @SuppressWarnings("java:S107")
    public RuleSetEntity(Long cropId, int versionNumber, BigDecimal moistureMin, BigDecimal moistureMax,
                         BigDecimal moistureZeroLimit, int freshDays, int staleDays, int maxDaysSinceHarvest,
                         int weightMoisture, int weightFreshness, int weightStorage, int weightEvidence,
                         String storageMapping, int minEvidenceSamples, int likelyThreshold, int unlikelyThreshold,
                         int waitMediumMinutes, int waitHighMinutes, BigDecimal penaltyMedium, BigDecimal penaltyHigh,
                         String notes, Long createdBy, LocalDateTime createdAt) {
        this.cropId = cropId;
        this.versionNumber = versionNumber;
        this.moistureMin = moistureMin;
        this.moistureMax = moistureMax;
        this.moistureZeroLimit = moistureZeroLimit;
        this.freshDays = freshDays;
        this.staleDays = staleDays;
        this.maxDaysSinceHarvest = maxDaysSinceHarvest;
        this.weightMoisture = weightMoisture;
        this.weightFreshness = weightFreshness;
        this.weightStorage = weightStorage;
        this.weightEvidence = weightEvidence;
        this.storageMapping = storageMapping;
        this.minEvidenceSamples = minEvidenceSamples;
        this.likelyThreshold = likelyThreshold;
        this.unlikelyThreshold = unlikelyThreshold;
        this.waitMediumMinutes = waitMediumMinutes;
        this.waitHighMinutes = waitHighMinutes;
        this.penaltyMedium = penaltyMedium;
        this.penaltyHigh = penaltyHigh;
        this.notes = notes;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getCropId() { return cropId; }
    public int getVersionNumber() { return versionNumber; }
    public BigDecimal getMoistureMin() { return moistureMin; }
    public BigDecimal getMoistureMax() { return moistureMax; }
    public BigDecimal getMoistureZeroLimit() { return moistureZeroLimit; }
    public int getFreshDays() { return freshDays; }
    public int getStaleDays() { return staleDays; }
    public int getMaxDaysSinceHarvest() { return maxDaysSinceHarvest; }
    public int getWeightMoisture() { return weightMoisture; }
    public int getWeightFreshness() { return weightFreshness; }
    public int getWeightStorage() { return weightStorage; }
    public int getWeightEvidence() { return weightEvidence; }
    public String getStorageMapping() { return storageMapping; }
    public int getMinEvidenceSamples() { return minEvidenceSamples; }
    public int getLikelyThreshold() { return likelyThreshold; }
    public int getUnlikelyThreshold() { return unlikelyThreshold; }
    public int getWaitMediumMinutes() { return waitMediumMinutes; }
    public int getWaitHighMinutes() { return waitHighMinutes; }
    public BigDecimal getPenaltyMedium() { return penaltyMedium; }
    public BigDecimal getPenaltyHigh() { return penaltyHigh; }
    public String getNotes() { return notes; }
    public boolean isActive() { return active; }
    public LocalDateTime getActivatedAt() { return activatedAt; }
    public Long getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
