package com.agriconnect.centre.domain;

import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Validator;
import java.util.Locale;
import java.util.Objects;

/**
 * A procurement centre. The system issues its code (INPC00001, ...) and it never changes (FR-3.2). The place is a
 * picklist state and district, optionally a village, plus a free-text street address. Centres are never deleted.
 */
public record Centre(Long id, String code, String name, LocationRef location, String address, boolean active) {

    public static final String CODE_PREFIX = "INPC";

    public Centre {
        Objects.requireNonNull(code);
        Objects.requireNonNull(location);
    }

    public static String codeFor(long sequence) {
        if (sequence < 1) {
            throw new IllegalArgumentException("Sequence starts at 1");
        }
        return CODE_PREFIX + String.format("%05d", sequence);
    }

    public static Centre create(String code, String name, LocationRef location, String address) {
        validateDetails(name, address);
        return new Centre(null, normaliseCode(code), name.trim(), location, address.trim(), true);
    }

    public Centre withDetails(String newName, LocationRef newLocation, String newAddress) {
        validateDetails(newName, newAddress);
        return new Centre(id, code, newName.trim(), newLocation, newAddress.trim(), active);
    }

    public Centre activate() {
        if (active) {
            throw new ConflictException("ALREADY_ACTIVE", "This centre is already active.");
        }
        return new Centre(id, code, name, location, address, true);
    }

    public Centre deactivate() {
        if (!active) {
            throw new ConflictException("ALREADY_INACTIVE", "This centre is already inactive.");
        }
        return new Centre(id, code, name, location, address, false);
    }

    public String district() {
        return location.district();
    }

    public long districtId() {
        return location.districtId();
    }

    public static String normaliseCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private static void validateDetails(String name, String address) {
        new Validator()
                .required("name", name, "Centre name").maxLength("name", name, 120, "Centre name")
                .required("address", address, "Address").maxLength("address", address, 200, "Address")
                .throwIfInvalid();
    }
}
