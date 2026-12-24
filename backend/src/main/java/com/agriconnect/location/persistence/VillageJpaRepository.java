package com.agriconnect.location.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VillageJpaRepository extends JpaRepository<VillageEntity, Long> {
    List<VillageEntity> findByDistrictIdOrderByNameAsc(Long districtId);

    List<VillageEntity> findByDistrictIdAndActiveTrueOrderByNameAsc(Long districtId);

    boolean existsByDistrictIdAndNameIgnoreCase(Long districtId, String name);

    boolean existsByDistrictIdAndNameIgnoreCaseAndIdNot(Long districtId, String name, Long id);
}
