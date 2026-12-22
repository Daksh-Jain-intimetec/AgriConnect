package com.agriconnect.procurement.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Procurement lifecycle. A procurement is prepared from an eligible inspection and then approved or declined by
 * the centre's manager or an admin. Both outcomes are final.
 */
public enum ProcurementStatus {
    PENDING_APPROVAL, APPROVED, REJECTED;

    public Set<ProcurementStatus> next() {
        return switch (this) {
            case PENDING_APPROVAL -> EnumSet.of(APPROVED, REJECTED);
            case APPROVED, REJECTED -> EnumSet.noneOf(ProcurementStatus.class);
        };
    }

    public boolean canMoveTo(ProcurementStatus target) {
        return next().contains(target);
    }
}
