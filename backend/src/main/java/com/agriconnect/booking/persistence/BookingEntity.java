package com.agriconnect.booking.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Insert-only mapping; status changes go through the conditional update in {@link BookingJpaRepository}. */
@Entity
@Table(name = "bookings")
public class BookingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, length = 20)
    private String reference;

    @Column(name = "farmer_id", nullable = false, updatable = false)
    private Long farmerId;

    @Column(name = "slot_id", nullable = false, updatable = false)
    private Long slotId;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(name = "slot_date", nullable = false, updatable = false)
    private LocalDate slotDate;

    @Column(name = "declared_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal declaredQty;

    @Column(nullable = false, updatable = false)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false, updatable = false)
    private long version;

    protected BookingEntity() {
    }

    public BookingEntity(String reference, Long farmerId, Long slotId, Long centreId, Long cropId, LocalDate slotDate,
                         BigDecimal declaredQty, String status, LocalDateTime now) {
        this.reference = reference;
        this.farmerId = farmerId;
        this.slotId = slotId;
        this.centreId = centreId;
        this.cropId = cropId;
        this.slotDate = slotDate;
        this.declaredQty = declaredQty;
        this.status = status;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Long getFarmerId() { return farmerId; }
    public Long getSlotId() { return slotId; }
    public Long getCentreId() { return centreId; }
    public Long getCropId() { return cropId; }
    public LocalDate getSlotDate() { return slotDate; }
    public BigDecimal getDeclaredQty() { return declaredQty; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
