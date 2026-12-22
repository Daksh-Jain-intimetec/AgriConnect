package com.agriconnect.advisor.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface AiGateRepository {

    Optional<AiGateStatus> find(long centreId);

    List<AiGateStatus> findAll(Collection<Long> centreIds);

    AiGateStatus save(AiGateStatus status);

    /** COMPLETED bookings per centre, for every centre (centres with none map to 0). */
    Map<Long, Long> completedBookingsByCentre();
}
