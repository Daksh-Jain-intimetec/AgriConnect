package com.agriconnect.support;

import com.agriconnect.location.domain.LocationRef;

/** Fixed places for tests that do not exercise the picklists themselves. */
public final class TestPlaces {

    public static final LocationRef NANDYAL = new LocationRef(1, "Andhra Pradesh", 10, "Kurnool", 100L, "Nandyal");
    public static final LocationRef DHONE = new LocationRef(1, "Andhra Pradesh", 10, "Kurnool", 101L, "Dhone");
    public static final LocationRef KURNOOL = new LocationRef(1, "Andhra Pradesh", 10, "Kurnool", null, null);
    public static final LocationRef ANANTAPUR = new LocationRef(1, "Andhra Pradesh", 11, "Anantapur", null, null);

    private TestPlaces() {
    }
}
