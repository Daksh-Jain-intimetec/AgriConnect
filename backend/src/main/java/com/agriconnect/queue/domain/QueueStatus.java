package com.agriconnect.queue.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * FR-6.5. A token waits, is called forward, is served (inspection in progress) and completes when the
 * inspection is recorded. Only a token that has not started service can become a no-show.
 */
public enum QueueStatus {
    WAITING, CALLED, IN_SERVICE, COMPLETED, NO_SHOW;

    public Set<QueueStatus> next() {
        return switch (this) {
            case WAITING -> EnumSet.of(CALLED, NO_SHOW);
            case CALLED -> EnumSet.of(IN_SERVICE, COMPLETED, NO_SHOW);
            case IN_SERVICE -> EnumSet.of(COMPLETED);
            case COMPLETED, NO_SHOW -> EnumSet.noneOf(QueueStatus.class);
        };
    }

    public boolean canMoveTo(QueueStatus target) {
        return next().contains(target);
    }

    /** True while the farmer is at the counter and may be inspected. */
    public boolean isAtCounter() {
        return this == CALLED || this == IN_SERVICE;
    }
}
