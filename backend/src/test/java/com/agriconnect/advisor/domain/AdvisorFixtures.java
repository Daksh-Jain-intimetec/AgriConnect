package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Wheat rule set matching the V5 seed: moisture 10-14% (zero at 20%), fresh 30 days, stale 120 days. */
final class AdvisorFixtures {

    private AdvisorFixtures() {
    }

    static RuleSetTerms wheatTerms() {
        return new RuleSetTerms(new BigDecimal("10"), new BigDecimal("14"), new BigDecimal("20"), 30, 120, 365,
                40, 20, 15, 25, Map.of("Warehouse or covered godown", BigDecimal.ONE,
                "Covered shed", new BigDecimal("0.8"), "Open field", new BigDecimal("0.2")),
                30, 70, 45, 15, 45, new BigDecimal("0.10"), new BigDecimal("0.25"), null);
    }

    static RuleSet wheat() {
        return RuleSet.draft(1, 1, wheatTerms(), 1, Instant.parse("2026-12-01T00:00:00Z"));
    }

    static ScoringContext context(String moisture, int days, String storage, int samples, int successes) {
        return new ScoringContext(wheat(), new BigDecimal(moisture), days, storage, Evidence.of(samples, successes));
    }
}
