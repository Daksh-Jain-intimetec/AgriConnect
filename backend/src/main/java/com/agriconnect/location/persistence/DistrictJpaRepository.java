package com.agriconnect.location.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DistrictJpaRepository extends JpaRepository<DistrictEntity, Long> {
    List<DistrictEntity> findByStateIdOrderByNameAsc(Long stateId);

    List<DistrictEntity> findByStateIdAndActiveTrueOrderByNameAsc(Long stateId);

    boolean existsByStateIdAndNameIgnoreCase(Long stateId, String name);

    boolean existsByStateIdAndNameIgnoreCaseAndIdNot(Long stateId, String name, Long id);
}
