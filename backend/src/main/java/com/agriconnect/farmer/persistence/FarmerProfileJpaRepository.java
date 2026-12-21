package com.agriconnect.farmer.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FarmerProfileJpaRepository extends JpaRepository<FarmerProfileEntity, Long> {

    Optional<FarmerProfileEntity> findByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FarmerProfileEntity f where f.userId = :userId")
    Optional<FarmerProfileEntity> lockByUserId(@Param("userId") Long userId);
}
