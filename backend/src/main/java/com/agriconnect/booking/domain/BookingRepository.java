package com.agriconnect.booking.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface BookingRepository {

    Optional<Booking> findById(long id);

    List<Booking> findByIds(java.util.Collection<Long> ids);

    Optional<Booking> findByReference(String reference);

    boolean existsByReference(String reference);

    /** True when the farmer already holds a CONFIRMED or CHECKED_IN booking in this slot. */
    boolean hasActiveBooking(long farmerId, long slotId);

    Page<Booking> findByFarmer(long farmerId, BookingStatus status, PageRequest pageRequest);

    Page<Booking> search(BookingSearch search, PageRequest pageRequest);

    Map<BookingStatus, Long> countByStatus(long centreId, LocalDate date);

    /** Inserts a new CONFIRMED booking and its first history row. */
    Booking create(Booking booking, long actorId);

    /**
     * Moves the booking to {@code changed.status()} only if it is still in {@code expected} status, and writes
     * a history row. Returns false, changing nothing, if someone else changed it first.
     */
    boolean changeStatus(Booking changed, BookingStatus expected, long actorId, String reason);

    List<BookingStatusChange> history(long bookingId);
}
