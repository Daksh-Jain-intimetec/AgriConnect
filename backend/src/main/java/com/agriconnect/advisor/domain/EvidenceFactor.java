package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * The Wilson lower bound of past acceptance at this centre, for this crop and moisture band. With fewer past
 * inspections than the configured minimum, the factor is scaled down in proportion (section 10.2).
 */
public final class EvidenceFactor implements ScoringFactor {

    public static final String CODE = "EVIDENCE";

    @Override
    public FactorScore score(ScoringContext c) {
        Evidence e = c.evidence();
        RuleSet r = c.rules();
        BigDecimal share = e.lowerBound();
        if (e.isLowConfidence(r)) {
            share = share.multiply(BigDecimal.valueOf(e.samples()))
                    .divide(BigDecimal.valueOf(r.minEvidenceSamples()), MathContext.DECIMAL64);
        }
        String rate = e.lowerBound().movePointRight(2).setScale(0, RoundingMode.HALF_UP).toPlainString();
        String explanation = e.samples() == 0
                ? "No past inspections at this centre for produce in this moisture band."
                : e.samples() + " past inspections at this centre in this moisture band; at least " + rate
                        + "% were accepted (Wilson lower bound " + e.lowerBound().toPlainString() + ").";
        if (e.isLowConfidence(r)) {
            explanation += " That is fewer than " + r.minEvidenceSamples() + ", so this is a low-confidence estimate.";
        }
        return FactorScore.of(CODE, "Past acceptance at this centre", r.weights().evidence(), share, explanation, null);
    }
}
