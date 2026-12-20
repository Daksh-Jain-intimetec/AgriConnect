package com.agriconnect.identity.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAssignmentJpaRepository extends JpaRepository<StaffAssignmentEntity, Long> {

    List<StaffAssignmentEntity> findByUserIdAndActiveTrue(Long userId);

    List<StaffAssignmentEntity> findByCentreIdAndActiveTrueOrderByAssignedAtAsc(Long centreId);

    Optional<StaffAssignmentEntity> findByUserIdAndCentreId(Long userId, Long centreId);
}
