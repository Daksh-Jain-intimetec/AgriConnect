package com.agriconnect.booking.domain;

import java.time.LocalDateTime;

/**
 * FR-5.5. A farmer may cancel a confirmed booking until {@code cutoffHours} before the slot starts. Centre
 * managers and admins may cancel any confirmed booking, with a reason, until it is checked in.
 */
public record CancellationPolicy(int cutoffHours) {

    public CancellationPolicy {
        if (cutoffHours < 0) {
            throw new IllegalArgumentException("cutoffHours must not be negative");
        }
    }

    public LocalDateTime farmerDeadline(LocalDateTime slotStart) {
        return slotStart.minusHours(cutoffHours);
    }

    public boolean farmerMayCancel(LocalDateTime slotStart, LocalDateTime now) {
        return !now.isAfter(farmerDeadline(slotStart));
    }
}
