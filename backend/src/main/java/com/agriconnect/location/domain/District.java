package com.agriconnect.location.domain;

public record District(Long id, long stateId, String name, boolean active) {

    public static District create(long stateId, String name) {
        return new District(null, stateId, Places.cleanName(name, "name", "District name", Places.DISTRICT_MAX),
                true);
    }

    public District renamed(String newName) {
        return new District(id, stateId, Places.cleanName(newName, "name", "District name", Places.DISTRICT_MAX),
                active);
    }

    public District withActive(boolean value) {
        return new District(id, stateId, name, value);
    }
}
