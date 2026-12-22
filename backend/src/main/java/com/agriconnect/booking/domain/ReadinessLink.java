package com.agriconnect.booking.domain;

/**
 * Links a farmer's saved readiness assessment to the booking they made from it (FR-13.8). Implemented by the
 * advisor module, so booking does not depend on it; the advisor never creates or changes bookings itself.
 */
public interface ReadinessLink {

    /** Throws if the assessment is not the farmer's, is for another centre or crop, or is already linked. */
    void link(long assessmentId, Booking booking);
}
