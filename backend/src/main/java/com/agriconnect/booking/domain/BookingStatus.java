package com.agriconnect.booking.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Booking lifecycle (FR-5.6). An inspected booking becomes COMPLETED when its procurement is approved or
 * declined, or straight away when the produce is rejected at inspection.
 *
 * <pre>
 * CONFIRMED -> CANCELLED | CHECKED_IN | NO_SHOW
 * CHECKED_IN -> INSPECTED | NO_SHOW
 * INSPECTED -> COMPLETED
 * </pre>
 */
public enum BookingStatus {
    CONFIRMED, CANCELLED, CHECKED_IN, INSPECTED, COMPLETED, NO_SHOW;

    public Set<BookingStatus> next() {
        return switch (this) {
            case CONFIRMED -> EnumSet.of(CANCELLED, CHECKED_IN, NO_SHOW);
            case CHECKED_IN -> EnumSet.of(INSPECTED, NO_SHOW);
            case INSPECTED -> EnumSet.of(COMPLETED);
            case CANCELLED, COMPLETED, NO_SHOW -> EnumSet.noneOf(BookingStatus.class);
        };
    }

    public boolean canMoveTo(BookingStatus target) {
        return next().contains(target);
    }

    /** Statuses that still hold the farmer's place in a slot. */
    public boolean isActive() {
        return this == CONFIRMED || this == CHECKED_IN;
    }
}
