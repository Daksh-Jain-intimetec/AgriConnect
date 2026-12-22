package com.agriconnect.advisor.web;

import com.agriconnect.advisor.domain.AiGateStatus;
import java.time.Instant;

/** The AI gate as centre responses show it (section 11.9): enabled flag, progress and Coming Soon status. */
public record AiStatusView(boolean aiEnabled, String aiStatus, long completedBookingCount, int threshold,
                           String progressLabel, Instant enabledAt, Instant lastCountedAt) {

    public static AiStatusView from(AiGateStatus s) {
        String status = s.isOpen() ? "ENABLED" : s.adminDisabled() ? "DISABLED_BY_ADMIN" : "COMING_SOON";
        return new AiStatusView(s.isOpen(), status, s.completedBookings(), s.threshold(), s.progressLabel(),
                s.enabledAt(), s.lastCountedAt());
    }
}
