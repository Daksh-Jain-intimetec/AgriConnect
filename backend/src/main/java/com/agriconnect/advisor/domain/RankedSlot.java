package com.agriconnect.advisor.domain;

import java.math.BigDecimal;

/**
 * A slot with its combined score (0-100) and the parts behind it: readiness fit at arrival, capacity factor and
 * congestion penalty (section 10.2).
 */
public record RankedSlot(long slotId, int rank, BigDecimal combinedScore, BigDecimal readinessFit,
                         BigDecimal capacityFactor, BigDecimal congestionPenalty, WaitBand waitBand,
                         int daysSinceHarvestAtArrival, String note) {
}
