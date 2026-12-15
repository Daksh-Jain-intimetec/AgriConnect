package com.agriconnect.identity.persistence;

import com.agriconnect.identity.domain.StaffAssignmentRepository;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaStaffAssignmentRepository implements StaffAssignmentRepository {

    private final StaffAssignmentJpaRepository jpa;

    public JpaStaffAssignmentRepository(StaffAssignmentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Set<Long> activeCentreIdsFor(long userId) {
        return jpa.findByUserIdAndActiveTrue(userId).stream()
                .map(StaffAssignmentEntity::getCentreId)
                .collect(Collectors.toUnmodifiableSet());
    }
}
