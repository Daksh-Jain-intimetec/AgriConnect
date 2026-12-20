package com.agriconnect.centre.domain;

/** Whether a centre currently accepts a crop for booking (FR-3.3). */
public record CentreCrop(Long id, long centreId, long cropId, boolean accepting) {

    public static CentreCrop notAccepting(long centreId, long cropId) {
        return new CentreCrop(null, centreId, cropId, false);
    }

    public CentreCrop withAccepting(boolean value) {
        return new CentreCrop(id, centreId, cropId, value);
    }
}
