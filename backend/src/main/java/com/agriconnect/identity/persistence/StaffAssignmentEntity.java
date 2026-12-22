package com.agriconnect.identity.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "staff_centre_assignments")
public class StaffAssignmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private Long centreId;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "can_manage_rates", nullable = false)
    private boolean canManageRates;

    @Column(name = "can_manage_payments", nullable = false)
    private boolean canManagePayments;

    @Column(name = "assigned_by")
    private Long assignedBy;

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;

    protected StaffAssignmentEntity() {
    }

    public StaffAssignmentEntity(Long userId, Long centreId, LocalDateTime assignedAt) {
        this.userId = userId;
        this.centreId = centreId;
        this.active = true;
        this.assignedAt = assignedAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getCentreId() { return centreId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isCanManageRates() { return canManageRates; }
    public void setCanManageRates(boolean canManageRates) { this.canManageRates = canManageRates; }
    public boolean isCanManagePayments() { return canManagePayments; }
    public void setCanManagePayments(boolean canManagePayments) { this.canManagePayments = canManagePayments; }
    public Long getAssignedBy() { return assignedBy; }
    public void setAssignedBy(Long assignedBy) { this.assignedBy = assignedBy; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
}
