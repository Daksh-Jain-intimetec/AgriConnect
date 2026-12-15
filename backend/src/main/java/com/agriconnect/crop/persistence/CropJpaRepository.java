package com.agriconnect.crop.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropJpaRepository extends JpaRepository<CropEntity, Long> {

    List<CropEntity> findByActiveTrueOrderByNameAsc();
}
