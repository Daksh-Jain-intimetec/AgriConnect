package com.agriconnect.slot.domain;

public enum SlotStatus {
    /** Open for new bookings while capacity remains. */
    OPEN,
    /** Closed to new bookings by a manager; existing bookings stand (FR-4.8). */
    CLOSED,
    /** Withdrawn before anyone booked it. Kept for history, never offered again. */
    INACTIVE
}
