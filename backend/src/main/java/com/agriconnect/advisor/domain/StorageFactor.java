package com.agriconnect.advisor.domain;

import java.math.BigDecimal;

/** Points from the configured mapping of storage conditions to values between 0 and 1. */
public final class StorageFactor implements ScoringFactor {

    public static final String CODE = "STORAGE";

    @Override
    public FactorScore score(ScoringContext c) {
        RuleSet r = c.rules();
        BigDecimal value = r.storageMapping().getOrDefault(c.storage(), BigDecimal.ZERO);
        String best = r.bestStorage();
        boolean isBest = best == null || r.storageMapping().getOrDefault(best, BigDecimal.ZERO).compareTo(value) <= 0;
        return FactorScore.of(CODE, "Storage", r.weights().storage(), value,
                "Stored as: " + c.storage() + ".",
                isBest ? null : "Moving the produce to \"" + best + "\" storage would raise the score.");
    }
}
