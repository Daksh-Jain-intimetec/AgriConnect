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

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "centre_id", nullable = false)
    private Long centreId;

    @Column(nullable = false)
    private boolean active;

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
    public LocalDateTime getAssignedAt() { return assignedAt; }
}
