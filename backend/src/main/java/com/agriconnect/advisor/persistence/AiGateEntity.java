package com.agriconnect.advisor.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "centre_ai_enablement")
public class AiGateEntity {

    @Id
    @Column(name = "centre_id")
    private Long centreId;

    @Column(name = "completed_booking_count", nullable = false)
    private int completedBookingCount;

    @Column(nullable = false)
    private int threshold;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "admin_disabled", nullable = false)
    private boolean adminDisabled;

    @Column(name = "enabled_at")
    private LocalDateTime enabledAt;

    @Column(name = "last_counted_at")
    private LocalDateTime lastCountedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    protected AiGateEntity() {
    }

    public AiGateEntity(Long centreId) {
        this.centreId = centreId;
    }

    public void apply(int count, int newThreshold, boolean reached, boolean disabled, LocalDateTime enabledTime,
                      LocalDateTime countedTime, LocalDateTime now) {
        this.completedBookingCount = count;
        this.threshold = newThreshold;
        this.enabled = reached;
        this.adminDisabled = disabled;
        this.enabledAt = enabledTime;
        this.lastCountedAt = countedTime;
        this.updatedAt = now;
    }

    public Long getCentreId() { return centreId; }
    public int getCompletedBookingCount() { return completedBookingCount; }
    public int getThreshold() { return threshold; }
    public boolean isEnabled() { return enabled; }
    public boolean isAdminDisabled() { return adminDisabled; }
    public LocalDateTime getEnabledAt() { return enabledAt; }
    public LocalDateTime getLastCountedAt() { return lastCountedAt; }
}
