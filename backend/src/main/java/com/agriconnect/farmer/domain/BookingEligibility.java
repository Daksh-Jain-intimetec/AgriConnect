package com.agriconnect.farmer.domain;

/** The onboarding rule booking and the readiness advisor apply before letting a farmer go further. */
public interface BookingEligibility {

    /** Throws a ConflictException naming the missing step (mobile number or land record) if any. */
    void requireCanBook(FarmerProfile farmer);
}
