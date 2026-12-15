package com.agriconnect.identity.domain;

import java.util.Arrays;

/** Role codes; the ids match the rows seeded in V2__reference_data.sql. */
public enum Role {
    FARMER(1),
    PROCUREMENT_OFFICER(2),
    CENTRE_MANAGER(3),
    ADMIN(4);

    private final short id;

    Role(int id) {
        this.id = (short) id;
    }

    public short id() {
        return id;
    }

    public boolean isCentreStaff() {
        return this == PROCUREMENT_OFFICER || this == CENTRE_MANAGER;
    }

    public static Role fromId(short id) {
        return Arrays.stream(values())
                .filter(role -> role.id == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown role id " + id));
    }
}
