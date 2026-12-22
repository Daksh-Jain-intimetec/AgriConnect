package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Full points inside the configured moisture range, falling linearly outside it (section 10.2). Above the range
 * the factor reaches zero at the configured limit; below it, at the same distance under the range.
 */
public final class MoistureFactor implements ScoringFactor {

    public static final String CODE = "MOISTURE";

    @Override
    public FactorScore score(ScoringContext c) {
        RuleSet r = c.rules();
        BigDecimal m = c.moisture();
        String range = pct(r.moistureMin()) + "-" + pct(r.moistureMax()) + "%";
        int weight = r.weights().moisture();
        if (m.compareTo(r.moistureMax()) > 0) {
            BigDecimal share = ratio(r.moistureZeroLimit().subtract(m), r.moistureZeroLimit().subtract(r.moistureMax()));
            return FactorScore.of(CODE, "Moisture", weight, share,
                    "Moisture " + pct(m) + "% is above the target range of " + range + ".",
                    "Dry the produce to " + pct(r.moistureMax()) + "% moisture or below before the visit (target " + range + ").");
        }
        if (m.compareTo(r.moistureMin()) < 0) {
            BigDecimal span = r.moistureZeroLimit().subtract(r.moistureMax());
            BigDecimal zeroBelow = r.moistureMin().subtract(span).max(BigDecimal.ZERO);
            BigDecimal share = ratio(m.subtract(zeroBelow), r.moistureMin().subtract(zeroBelow));
            return FactorScore.of(CODE, "Moisture", weight, share,
                    "Moisture " + pct(m) + "% is below the target range of " + range + ".",
                    "Check the moisture reading; the configured target is " + range + ".");
        }
        return FactorScore.of(CODE, "Moisture", weight, BigDecimal.ONE,
                "Moisture " + pct(m) + "% is within the target range of " + range + ".", null);
    }

    static BigDecimal ratio(BigDecimal part, BigDecimal whole) {
        if (whole.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return part.divide(whole, MathContext.DECIMAL64);
    }

    static String pct(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
