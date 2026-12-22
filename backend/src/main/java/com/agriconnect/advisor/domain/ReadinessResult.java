package com.agriconnect.advisor.domain;

import java.util.List;

/** The advisor's answer for one set of inputs: score 0-100, band, confidence, factors and actions. */
public record ReadinessResult(int score, AcceptanceBand band, boolean lowConfidence, MoistureBand moistureBand,
                              Evidence evidence, List<FactorScore> factors, List<String> topFactors,
                              List<String> actions) {

    public ReadinessResult {
        factors = List.copyOf(factors);
        topFactors = List.copyOf(topFactors);
        actions = List.copyOf(actions);
    }
}
