package com.agriconnect.booking.domain;

import java.time.Instant;

/** One row of a booking's status history (FR-5.7). from is null for the initial CONFIRMED entry. */
public record BookingStatusChange(BookingStatus from, BookingStatus to, long actorId, String reason,
                                  Instant changedAt) {
}
