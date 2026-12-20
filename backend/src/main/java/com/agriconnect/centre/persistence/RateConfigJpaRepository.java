package com.agriconnect.centre.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RateConfigJpaRepository extends JpaRepository<RateConfigEntity, Long> {

    List<RateConfigEntity> findByCentreIdAndCropId(Long centreId, Long cropId);

    List<RateConfigEntity> findByCentreId(Long centreId);
}
