package com.agriconnect.inspection.persistence;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InspectionJpaRepository extends JpaRepository<InspectionEntity, Long> {

    List<InspectionEntity> findByBookingIdOrderByAttemptNumberAsc(Long bookingId);

    List<InspectionEntity> findByBookingIdInOrderByAttemptNumberAsc(Collection<Long> bookingIds);
}
