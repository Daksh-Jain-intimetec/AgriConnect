package com.agriconnect.centre.domain;

/** Where a rate sits relative to today. Derived, never stored. */
public enum RateStatus {
    SCHEDULED,
    CURRENT,
    ENDED,
    CANCELLED
}
