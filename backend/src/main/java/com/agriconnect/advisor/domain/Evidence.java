package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Past inspection outcomes for one centre, crop and moisture band (FR-13.4). Accepted and partially accepted
 * decisions count as successes.
 */
public record Evidence(int samples, int successes, BigDecimal lowerBound) {

    public static final int SCALE = 4;

    public static Evidence of(int samples, int successes) {
        double bound = WilsonBound.lowerBound(successes, samples);
        return new Evidence(samples, successes, BigDecimal.valueOf(bound).setScale(SCALE, RoundingMode.HALF_UP));
    }

    public boolean isLowConfidence(RuleSet rules) {
        return samples < rules.minEvidenceSamples();
    }
}
