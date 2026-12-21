package com.agriconnect.inspection.domain;

import java.util.Collection;
import java.util.List;

public interface InspectionRepository {

    Inspection save(Inspection inspection);

    /** All attempts for a booking, oldest first. */
    List<Inspection> findByBooking(long bookingId);

    List<Inspection> findByBookings(Collection<Long> bookingIds);
}
