package com.agriconnect.identity.persistence;

import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.StaffAssignmentRepository;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaStaffAssignmentRepository implements StaffAssignmentRepository {

    private final StaffAssignmentJpaRepository jpa;
    private final Clock clock;

    public JpaStaffAssignmentRepository(StaffAssignmentJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Set<Long> activeCentreIdsFor(long userId) {
        return jpa.findByUserIdAndActiveTrue(userId).stream()
                .map(StaffAssignmentEntity::getCentreId)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public List<StaffAssignment> activeFor(long userId) {
        return jpa.findByUserIdAndActiveTrue(userId).stream().map(JpaStaffAssignmentRepository::toDomain).toList();
    }

    @Override
    public Optional<StaffAssignment> find(long userId, long centreId) {
        return jpa.findByUserIdAndCentreId(userId, centreId).map(JpaStaffAssignmentRepository::toDomain);
    }

    @Override
    public List<StaffAssignment> activeAtCentre(long centreId) {
        return jpa.findByCentreIdAndActiveTrueOrderByAssignedAtAsc(centreId).stream()
                .map(JpaStaffAssignmentRepository::toDomain).toList();
    }

    @Override
    public StaffAssignment save(StaffAssignment assignment, long changedBy) {
        LocalDateTime now = LocalDateTime.now(clock);
        StaffAssignmentEntity entity;
        if (assignment.id() == null) {
            entity = new StaffAssignmentEntity(assignment.userId(), assignment.centreId(), now);
        } else {
            entity = jpa.findById(assignment.id())
                    .orElseThrow(() -> new NotFoundException("Staff assignment", assignment.id()));
            if (assignment.active() && !entity.isActive()) {
                entity.setAssignedAt(now);
            }
        }
        if (assignment.active() && (assignment.id() == null || !entity.isActive())) {
            entity.setAssignedBy(changedBy);
        }
        entity.setActive(assignment.active());
        entity.setCanManageRates(assignment.canManageRates());
        entity.setCanManagePayments(assignment.canManagePayments());
        return toDomain(jpa.save(entity));
    }

    private static StaffAssignment toDomain(StaffAssignmentEntity e) {
        return new StaffAssignment(e.getId(), e.getUserId(), e.getCentreId(), e.isActive(), e.isCanManageRates(),
                e.isCanManagePayments());
    }
}
