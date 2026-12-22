package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.util.Map;

/** A rule set as an admin enters it. Every value is checked by {@link RuleSet#draft}. */
public record RuleSetTerms(BigDecimal moistureMin, BigDecimal moistureMax, BigDecimal moistureZeroLimit,
                           Integer freshDays, Integer staleDays, Integer maxDaysSinceHarvest, Integer weightMoisture,
                           Integer weightFreshness, Integer weightStorage, Integer weightEvidence,
                           Map<String, BigDecimal> storageMapping, Integer minEvidenceSamples,
                           Integer likelyThreshold, Integer unlikelyThreshold, Integer waitMediumMinutes,
                           Integer waitHighMinutes, BigDecimal penaltyMedium, BigDecimal penaltyHigh, String notes) {

    public RuleSetTerms {
        storageMapping = storageMapping == null ? Map.of() : storageMapping;
    }
}
