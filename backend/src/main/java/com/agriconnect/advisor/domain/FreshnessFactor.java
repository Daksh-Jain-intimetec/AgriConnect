package com.agriconnect.advisor.domain;

import java.math.BigDecimal;

/** Full points up to the configured fresh days since harvest, then a linear fall to zero at the stale days. */
public final class FreshnessFactor implements ScoringFactor {

    public static final String CODE = "FRESHNESS";

    @Override
    public FactorScore score(ScoringContext c) {
        RuleSet r = c.rules();
        int days = c.daysSinceHarvest();
        int weight = r.weights().freshness();
        if (days <= r.freshDays()) {
            return FactorScore.of(CODE, "Freshness", weight, BigDecimal.ONE,
                    days + " days since harvest is within the " + r.freshDays() + "-day freshness limit.", null);
        }
        BigDecimal share = MoistureFactor.ratio(BigDecimal.valueOf(r.staleDays() - (long) days),
                BigDecimal.valueOf(r.staleDays() - (long) r.freshDays()));
        return FactorScore.of(CODE, "Freshness", weight, share,
                days + " days since harvest is past the " + r.freshDays() + "-day freshness limit.",
                "Bring the produce in as soon as you can; the score falls with every day after " + r.freshDays()
                        + " days since harvest.");
    }
}
