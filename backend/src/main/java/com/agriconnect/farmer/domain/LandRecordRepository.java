package com.agriconnect.farmer.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.List;
import java.util.Optional;

public interface LandRecordRepository {

    List<LandRecord> findActiveByFarmer(long farmerId);

    Optional<LandRecord> findById(long id);

    boolean existsActive(long farmerId, String surveyNumber, long villageId);

    boolean hasVerified(long farmerId);

    /** Active records in a status, oldest submission first, for the verification queue. */
    Page<LandRecord> findByStatus(VerificationStatus status, PageRequest pageRequest);

    LandRecord save(LandRecord record);
}
