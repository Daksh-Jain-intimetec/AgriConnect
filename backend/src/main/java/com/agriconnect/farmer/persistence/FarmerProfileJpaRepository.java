package com.agriconnect.farmer.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FarmerProfileJpaRepository extends JpaRepository<FarmerProfileEntity, Long> {

    Optional<FarmerProfileEntity> findByUserId(Long userId);
}
