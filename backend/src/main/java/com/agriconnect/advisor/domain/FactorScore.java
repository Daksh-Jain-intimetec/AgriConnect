package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * What one factor contributed: points out of its weight, a plain-language explanation and, where something can be
 * done, an action that would raise the score (FR-13.7).
 */
public record FactorScore(String code, String label, int weight, BigDecimal points, Effect effect, String explanation,
                          String action) {

    public static final int SCALE = 2;
    private static final BigDecimal GOOD = new BigDecimal("0.80");
    private static final BigDecimal POOR = new BigDecimal("0.50");

    public static FactorScore of(String code, String label, int weight, BigDecimal share, String explanation,
                                 String action) {
        BigDecimal bounded = share.max(BigDecimal.ZERO).min(BigDecimal.ONE);
        BigDecimal points = bounded.multiply(BigDecimal.valueOf(weight)).setScale(SCALE, RoundingMode.HALF_UP);
        Effect effect = bounded.compareTo(GOOD) >= 0 ? Effect.POSITIVE
                : bounded.compareTo(POOR) < 0 ? Effect.NEGATIVE : Effect.NEUTRAL;
        return new FactorScore(code, label, weight, points, effect, explanation, action);
    }

    /** How far the factor pulled the score away from the middle; the top three are shown first. */
    public BigDecimal influence() {
        return points.subtract(BigDecimal.valueOf(weight).divide(BigDecimal.valueOf(2), SCALE, RoundingMode.HALF_UP)).abs();
    }
}
