package com.agriconnect.advisor.persistence;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentJpaRepository extends JpaRepository<AssessmentEntity, Long> {

    Optional<AssessmentEntity> findByBookingId(Long bookingId);

    Optional<AssessmentEntity> findFirstByFarmerIdOrderByCreatedAtDescIdDesc(Long farmerId);

    Page<AssessmentEntity> findByFarmerIdOrderByCreatedAtDescIdDesc(Long farmerId, Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE readiness_assessments SET booking_id = :bookingId WHERE id = :id AND booking_id IS NULL",
            nativeQuery = true)
    int linkBooking(@Param("id") long id, @Param("bookingId") long bookingId);
}
