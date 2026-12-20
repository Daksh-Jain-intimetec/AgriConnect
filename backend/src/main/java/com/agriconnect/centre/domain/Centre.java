package com.agriconnect.centre.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Validator;
import java.util.Locale;
import java.util.regex.Pattern;

/** A procurement centre. The code is unique and fixed once created (FR-3.2); centres are never deleted. */
public record Centre(Long id, String code, String name, String district, String location, boolean active) {

    private static final Pattern CODE = Pattern.compile("^[A-Z0-9][A-Z0-9-]{1,19}$");

    public static Centre create(String code, String name, String district, String location) {
        Validator validator = new Validator()
                .required("code", code, "Centre code")
                .check(code == null || code.isBlank() || CODE.matcher(normaliseCode(code)).matches(), "code",
                        "Use 2-20 capital letters, digits or hyphens (e.g. KNL-01).");
        validateDetails(validator, name, district, location);
        validator.throwIfInvalid();
        return new Centre(null, normaliseCode(code), name.trim(), district.trim(), location.trim(), true);
    }

    public Centre withDetails(String newName, String newDistrict, String newLocation) {
        Validator validator = new Validator();
        validateDetails(validator, newName, newDistrict, newLocation);
        validator.throwIfInvalid();
        return new Centre(id, code, newName.trim(), newDistrict.trim(), newLocation.trim(), active);
    }

    public Centre activate() {
        if (active) {
            throw new ConflictException("ALREADY_ACTIVE", "This centre is already active.");
        }
        return new Centre(id, code, name, district, location, true);
    }

    public Centre deactivate() {
        if (!active) {
            throw new ConflictException("ALREADY_INACTIVE", "This centre is already inactive.");
        }
        return new Centre(id, code, name, district, location, false);
    }

    public static String normaliseCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private static void validateDetails(Validator validator, String name, String district, String location) {
        validator
                .required("name", name, "Centre name").maxLength("name", name, 120, "Centre name")
                .required("district", district, "District").maxLength("district", district, 80, "District")
                .required("location", location, "Location").maxLength("location", location, 200, "Location");
    }
}
