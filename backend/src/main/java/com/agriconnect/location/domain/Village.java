package com.agriconnect.location.domain;

public record Village(Long id, long districtId, String name, boolean active) {

    public static Village create(long districtId, String name) {
        return new Village(null, districtId, Places.cleanName(name, "name", "Village name", Places.VILLAGE_MAX),
                true);
    }

    public Village renamed(String newName) {
        return new Village(id, districtId, Places.cleanName(newName, "name", "Village name", Places.VILLAGE_MAX),
                active);
    }

    public Village withActive(boolean value) {
        return new Village(id, districtId, name, value);
    }
}
