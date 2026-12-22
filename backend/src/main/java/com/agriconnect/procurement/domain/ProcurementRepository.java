package com.agriconnect.procurement.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProcurementRepository {

    Optional<Procurement> findById(long id);

    Optional<Procurement> findByBooking(long bookingId);

    List<Procurement> findByBookings(Collection<Long> bookingIds);

    /** Inserts a new procurement. Throws a conflict if the booking already has one (FR-8.7). */
    Procurement create(Procurement procurement);

    /** Saves the decision only if the procurement is still in {@code expected} status. */
    boolean update(Procurement changed, ProcurementStatus expected);

    Page<Procurement> search(ProcurementSearch search, PageRequest pageRequest);

    /** Inspected bookings at a centre with accepted produce and no procurement yet, oldest inspection first. */
    Page<Long> bookingsAwaitingProcurement(long centreId, PageRequest pageRequest);
}
