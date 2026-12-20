package com.agriconnect.centre.domain;

import java.util.List;
import java.util.Optional;

public interface RateConfigRepository {

    Optional<RateConfig> findById(long id);

    List<RateConfig> findByCentreAndCrop(long centreId, long cropId);

    List<RateConfig> findByCentre(long centreId);

    RateConfig save(RateConfig rate, long changedBy);
}
