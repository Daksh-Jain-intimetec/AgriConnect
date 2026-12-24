package com.agriconnect.requirement.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "crop_requirements")
public class CropRequirementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(precision = 12, scale = 2, updatable = false)
    private BigDecimal quantity;

    @Column(name = "needed_from", nullable = false, updatable = false)
    private LocalDate neededFrom;

    @Column(name = "needed_to", nullable = false, updatable = false)
    private LocalDate neededTo;

    @Column(updatable = false)
    private String note;

    @Column(nullable = false)
    private String status;

    @Column(name = "farmers_notified", nullable = false)
    private int farmersNotified;

    @Column(name = "created_by", nullable = false, updatable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "closed_by")
    private Long closedBy;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Version
    private long version;

    protected CropRequirementEntity() {
    }

    public CropRequirementEntity(Long centreId, Long cropId, BigDecimal quantity, LocalDate neededFrom,
                                 LocalDate neededTo, String note, Long createdBy, LocalDateTime createdAt) {
        this.centreId = centreId;
        this.cropId = cropId;
        this.quantity = quantity;
        this.neededFrom = neededFrom;
        this.neededTo = neededTo;
        this.note = note;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getCentreId() { return centreId; }
    public Long getCropId() { return cropId; }
    public BigDecimal getQuantity() { return quantity; }
    public LocalDate getNeededFrom() { return neededFrom; }
    public LocalDate getNeededTo() { return neededTo; }
    public String getNote() { return note; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getFarmersNotified() { return farmersNotified; }
    public void setFarmersNotified(int farmersNotified) { this.farmersNotified = farmersNotified; }
    public Long getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getClosedBy() { return closedBy; }
    public void setClosedBy(Long closedBy) { this.closedBy = closedBy; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
