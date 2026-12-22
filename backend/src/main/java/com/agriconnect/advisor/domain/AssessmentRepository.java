package com.agriconnect.advisor.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Optional;

public interface AssessmentRepository {

    Assessment create(Assessment assessment);

    Optional<Assessment> findById(long id);

    Optional<Assessment> findByBooking(long bookingId);

    Optional<Assessment> latestForFarmer(long farmerId);

    Page<Assessment> findByFarmer(long farmerId, PageRequest pageRequest);

    /** Sets the booking only if the assessment is not linked yet. */
    boolean linkBooking(long assessmentId, long bookingId);
}
