package com.agriconnect.centre.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CentreCropJpaRepository extends JpaRepository<CentreCropEntity, Long> {

    List<CentreCropEntity> findByCentreId(Long centreId);

    List<CentreCropEntity> findByCropIdAndAcceptingTrue(Long cropId);

    Optional<CentreCropEntity> findByCentreIdAndCropId(Long centreId, Long cropId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CentreCropEntity c where c.centreId = :centreId and c.cropId = :cropId")
    Optional<CentreCropEntity> lockByCentreIdAndCropId(@Param("centreId") Long centreId, @Param("cropId") Long cropId);
}
