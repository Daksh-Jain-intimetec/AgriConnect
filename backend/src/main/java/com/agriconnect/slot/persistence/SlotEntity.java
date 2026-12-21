package com.agriconnect.slot.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Insert-only mapping. Capacity, reserved quantity and status change only through the conditional UPDATE
 * queries in {@link SlotJpaRepository}, so a stale entity can never overwrite a concurrent reservation.
 */
@Entity
@Table(name = "procurement_slots")
public class SlotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(name = "crop_id", nullable = false, updatable = false)
    private Long cropId;

    @Column(name = "slot_date", nullable = false, updatable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false, updatable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false, updatable = false)
    private LocalTime endTime;

    @Column(name = "capacity_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal capacityQty;

    @Column(name = "reserved_qty", nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal reservedQty;

    @Column(nullable = false, updatable = false)
    private String status;

    @Column(name = "created_by", updatable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false, updatable = false)
    private long version;

    protected SlotEntity() {
    }

    public SlotEntity(Long centreId, Long cropId, LocalDate slotDate, LocalTime startTime, LocalTime endTime,
                      BigDecimal capacityQty, String status, Long createdBy, LocalDateTime now) {
        this.centreId = centreId;
        this.cropId = cropId;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacityQty = capacityQty;
        this.reservedQty = BigDecimal.ZERO;
        this.status = status;
        this.createdBy = createdBy;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getCentreId() { return centreId; }
    public Long getCropId() { return cropId; }
    public LocalDate getSlotDate() { return slotDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public BigDecimal getCapacityQty() { return capacityQty; }
    public BigDecimal getReservedQty() { return reservedQty; }
    public String getStatus() { return status; }
}
