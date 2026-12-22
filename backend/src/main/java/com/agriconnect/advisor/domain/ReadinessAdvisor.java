package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Rules-first, explainable readiness scoring (FR-13.3 to FR-13.7). Pure Java with no clock or randomness: the same
 * inputs and rule-set version always give the same score (section 12.4).
 */
public final class ReadinessAdvisor {

    public static final int TOP_FACTORS = 3;

    private final List<ScoringFactor> factors;

    public ReadinessAdvisor(List<ScoringFactor> factors) {
        this.factors = List.copyOf(factors);
    }

    /** The four factors from section 10.2. */
    public static ReadinessAdvisor standard() {
        return new ReadinessAdvisor(List.of(new MoistureFactor(), new FreshnessFactor(), new StorageFactor(),
                new EvidenceFactor()));
    }

    public ReadinessResult assess(ScoringContext context) {
        List<FactorScore> scores = factors.stream().map(f -> f.score(context)).toList();
        BigDecimal total = scores.stream().map(FactorScore::points).reduce(BigDecimal.ZERO, BigDecimal::add);
        int score = Math.max(0, Math.min(Weights.TOTAL, total.setScale(0, RoundingMode.HALF_UP).intValue()));
        boolean lowConfidence = context.evidence().isLowConfidence(context.rules());
        List<String> top = scores.stream()
                .sorted(Comparator.comparing(FactorScore::influence).reversed().thenComparing(FactorScore::code))
                .limit(TOP_FACTORS)
                .map(FactorScore::code)
                .toList();
        List<String> actions = scores.stream().map(FactorScore::action).filter(Objects::nonNull).toList();
        return new ReadinessResult(score, AcceptanceBand.of(score, context.rules(), lowConfidence), lowConfidence,
                MoistureBand.of(context.rules(), context.moisture()), context.evidence(), scores, top, actions);
    }
}
