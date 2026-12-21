package com.agriconnect.booking.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Quantity;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A farmer's reservation of quantity in one slot. The farmer is always the authenticated user's own profile
 * (FR-5.3); centre, crop and date are copied from the slot when the booking is made.
 */
public record Booking(Long id, String reference, long farmerId, long slotId, long centreId, long cropId,
                      LocalDate slotDate, Quantity declaredQuantity, BookingStatus status, Instant createdAt,
                      Instant updatedAt) {

    public static Booking confirm(String reference, long farmerId, long slotId, long centreId, long cropId,
                                  LocalDate slotDate, Quantity quantity) {
        return new Booking(null, reference, farmerId, slotId, centreId, cropId, slotDate, quantity,
                BookingStatus.CONFIRMED, null, null);
    }

    /** Checks the move is allowed and returns the booking in its new status. */
    public Booking moveTo(BookingStatus target) {
        if (!status.canMoveTo(target)) {
            throw new ConflictException("INVALID_STATUS_TRANSITION",
                    "A " + describe(status) + " booking cannot become " + describe(target) + ".");
        }
        return new Booking(id, reference, farmerId, slotId, centreId, cropId, slotDate, declaredQuantity, target,
                createdAt, updatedAt);
    }

    private static String describe(BookingStatus status) {
        return status.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
    }
}
