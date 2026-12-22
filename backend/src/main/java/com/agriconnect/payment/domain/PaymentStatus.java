package com.agriconnect.payment.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Simulated payment states (FR-9.3) and the moves an authorised user may make (FR-9.4).
 *
 * <pre>
 * PENDING    -> PROCESSING | ON_HOLD
 * PROCESSING -> COMPLETED | FAILED | ON_HOLD
 * FAILED     -> PROCESSING (a new attempt) | ON_HOLD
 * ON_HOLD    -> PENDING | PROCESSING
 * COMPLETED  -> (final)
 * </pre>
 */
public enum PaymentStatus {
    PENDING, PROCESSING, COMPLETED, FAILED, ON_HOLD;

    public Set<PaymentStatus> next() {
        return switch (this) {
            case PENDING -> EnumSet.of(PROCESSING, ON_HOLD);
            case PROCESSING -> EnumSet.of(COMPLETED, FAILED, ON_HOLD);
            case FAILED -> EnumSet.of(PROCESSING, ON_HOLD);
            case ON_HOLD -> EnumSet.of(PENDING, PROCESSING);
            case COMPLETED -> EnumSet.noneOf(PaymentStatus.class);
        };
    }

    public boolean canMoveTo(PaymentStatus target) {
        return next().contains(target);
    }

    /** Moves that need a note the farmer and auditors can read. */
    public boolean needsNote() {
        return this == FAILED || this == ON_HOLD;
    }
}
