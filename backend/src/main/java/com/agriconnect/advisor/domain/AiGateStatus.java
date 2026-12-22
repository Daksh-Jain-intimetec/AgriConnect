package com.agriconnect.advisor.domain;

import java.time.Instant;

/**
 * The AI enablement gate for one centre (FR-12.8). The advisor and forecasting open once the centre has at least
 * the threshold of COMPLETED bookings. Once opened the gate stays open, even if the threshold is raised later,
 * unless an admin disables it.
 */
public record AiGateStatus(long centreId, long completedBookings, int threshold, boolean reached, boolean adminDisabled,
                           Instant enabledAt, Instant lastCountedAt) {

    public static AiGateStatus notCounted(long centreId, int threshold) {
        return new AiGateStatus(centreId, 0, threshold, false, false, null, null);
    }

    /** True when AI features may run at this centre. */
    public boolean isOpen() {
        return reached && !adminDisabled;
    }

    /** Applies a new daily count. Reaching the threshold opens the gate for good. */
    public AiGateStatus counted(long completed, int currentThreshold, Instant now) {
        boolean nowReached = reached || completed >= currentThreshold;
        return new AiGateStatus(centreId, completed, currentThreshold, nowReached, adminDisabled,
                !reached && nowReached ? now : enabledAt, now);
    }

    public AiGateStatus withAdminDisabled(boolean disabled) {
        return new AiGateStatus(centreId, completedBookings, threshold, reached, disabled, enabledAt, lastCountedAt);
    }

    /** For the Coming Soon tag, e.g. "412 / 1000 completed bookings". */
    public String progressLabel() {
        return completedBookings + " / " + threshold + " completed bookings";
    }
}
