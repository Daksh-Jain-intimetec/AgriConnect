package com.agriconnect.centre.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "centre_crops")
public class CentreCropEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(nullable = false)
    private boolean accepting;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected CentreCropEntity() {
    }

    public CentreCropEntity(Long centreId, Long cropId, LocalDateTime updatedAt) {
        this.centreId = centreId;
        this.cropId = cropId;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public Long getCentreId() { return centreId; }
    public Long getCropId() { return cropId; }
    public boolean isAccepting() { return accepting; }
    public void setAccepting(boolean accepting) { this.accepting = accepting; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
