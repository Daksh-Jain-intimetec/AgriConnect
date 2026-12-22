package com.agriconnect.advisor.domain;

import com.agriconnect.shared.domain.Quantity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * A saved readiness check (FR-13.9): inputs without personal identifiers, the rule-set version, the result and the
 * ranked slots. Saving never creates a booking; bookingId is set only when the farmer books from it.
 */
public record Assessment(Long id, long farmerId, long centreId, long cropId, long ruleSetId, int ruleSetVersion,
                         BigDecimal moisturePercent, int daysSinceHarvest, String storageCondition, Quantity quantity,
                         ReadinessResult result, List<RankedSlot> rankedSlots, Long bookingId, Instant createdAt) {

    public Assessment {
        rankedSlots = List.copyOf(rankedSlots);
    }
}
