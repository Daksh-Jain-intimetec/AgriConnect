package com.agriconnect.shared.web;

import com.agriconnect.shared.domain.ValidationException;

/** Reads the ?status=ACTIVE|INACTIVE filter used by master-data lists. Blank means any status. */
public final class StatusFilter {

    private StatusFilter() {
    }

    public static Boolean parse(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return switch (status.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "ACTIVE" -> Boolean.TRUE;
            case "INACTIVE" -> Boolean.FALSE;
            default -> throw ValidationException.single("status", "Status must be ACTIVE or INACTIVE.");
        };
    }
}
