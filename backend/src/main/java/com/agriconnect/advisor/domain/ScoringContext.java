package com.agriconnect.advisor.domain;

import java.math.BigDecimal;

/** Everything a factor may look at. It holds no personal identifiers (section 10.2 guardrails). */
public record ScoringContext(RuleSet rules, BigDecimal moisture, int daysSinceHarvest, String storage,
                             Evidence evidence) {

    public ScoringContext withDays(int days) {
        return new ScoringContext(rules, moisture, days, storage, evidence);
    }
}
