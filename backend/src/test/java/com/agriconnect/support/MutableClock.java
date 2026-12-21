package com.agriconnect.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A clock tests can move, in India time like the fixed clock. */
public final class MutableClock extends Clock {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private Instant now;

    public MutableClock(LocalDateTime localNow) {
        this.now = localNow.atZone(IST).toInstant();
    }

    public void set(LocalDateTime localNow) {
        this.now = localNow.atZone(IST).toInstant();
    }

    public void advance(Duration duration) {
        now = now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
        return IST;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Instant instant() {
        return now;
    }
}
