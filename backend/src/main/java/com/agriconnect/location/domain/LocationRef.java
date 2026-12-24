package com.agriconnect.location.domain;

import java.util.Objects;

/**
 * A resolved place: state, district and (optionally) village, with their names. Every address in the system is
 * stored as these ids, so the three picklists always agree with each other.
 */
public record LocationRef(long stateId, String state, long districtId, String district, Long villageId,
                          String village) {

    public LocationRef {
        Objects.requireNonNull(state);
        Objects.requireNonNull(district);
        if ((villageId == null) != (village == null)) {
            throw new IllegalArgumentException("Village id and name go together");
        }
    }

    public boolean hasVillage() {
        return villageId != null;
    }

    /** "Village, District, State", leaving out what is not set. */
    public String label() {
        return (village == null ? "" : village + ", ") + district + ", " + state;
    }
}
