package com.agriconnect.booking.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingStatusHistoryJpaRepository extends JpaRepository<BookingStatusHistoryEntity, Long> {

    List<BookingStatusHistoryEntity> findByBookingIdOrderByChangedAtAscIdAsc(Long bookingId);
}
