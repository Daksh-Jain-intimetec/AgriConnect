package com.agriconnect.farmer.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FarmerCropJpaRepository extends JpaRepository<FarmerCropEntity, Long> {

    List<FarmerCropEntity> findByFarmerIdAndActiveTrueOrderByIdAsc(Long farmerId);
}
