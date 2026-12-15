package com.agriconnect.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

public final class FixedClock {

    public static final Instant NOW = Instant.parse("2026-12-09T09:00:00Z");

    private FixedClock() {
    }

    public static Clock at9amIst() {
        return Clock.fixed(NOW, ZoneId.of("Asia/Kolkata"));
    }
}
