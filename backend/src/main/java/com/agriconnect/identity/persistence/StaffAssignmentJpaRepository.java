package com.agriconnect.identity.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAssignmentJpaRepository extends JpaRepository<StaffAssignmentEntity, Long> {

    List<StaffAssignmentEntity> findByUserIdAndActiveTrue(Long userId);
}
