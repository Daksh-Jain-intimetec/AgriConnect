package com.agriconnect.advisor.domain;

import java.math.BigDecimal;

/**
 * Where a moisture reading falls relative to a rule set's target range. Historical evidence is compared only
 * within the same band (FR-13.4), so wet produce is not judged by the record of dry produce.
 */
public enum MoistureBand {
    BELOW_RANGE, IN_RANGE, SLIGHTLY_ABOVE, FAR_ABOVE;

    public static MoistureBand of(RuleSet rules, BigDecimal moisture) {
        if (moisture.compareTo(rules.moistureMin()) < 0) {
            return BELOW_RANGE;
        }
        if (moisture.compareTo(rules.moistureMax()) <= 0) {
            return IN_RANGE;
        }
        return moisture.compareTo(rules.moistureZeroLimit()) < 0 ? SLIGHTLY_ABOVE : FAR_ABOVE;
    }
}
