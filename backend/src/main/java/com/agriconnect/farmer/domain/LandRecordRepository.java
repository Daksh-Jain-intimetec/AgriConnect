package com.agriconnect.farmer.domain;

import java.util.List;
import java.util.Optional;

public interface LandRecordRepository {

    List<LandRecord> findActiveByFarmer(long farmerId);

    Optional<LandRecord> findById(long id);

    boolean existsActive(long farmerId, String surveyNumber, String village);

    LandRecord save(LandRecord record);
}
