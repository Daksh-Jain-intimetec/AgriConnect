package com.agriconnect.advisor.domain;

import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;

/**
 * A farmer's readiness check (FR-13.1). Only crop, centre and produce details: no names, mobiles, land or payment
 * data ever reach the advisor (section 10.2 guardrails).
 */
public record ReadinessInput(Long centreId, Long cropId, BigDecimal moisturePercent, Integer daysSinceHarvest,
                             String storageCondition, BigDecimal quantity) {

    /**
     * FR-13.2: checks each value against the limits configured for the crop. Moisture limits come from the crop's
     * own "moisture" quality parameter when it has one.
     */
    public void validate(RuleSet rules, BigDecimal moistureLow, BigDecimal moistureHigh) {
        Validator v = new Validator()
                .required("centreId", centreId, "Centre")
                .required("cropId", cropId, "Crop")
                .required("moisturePercent", moisturePercent, "Moisture")
                .required("daysSinceHarvest", daysSinceHarvest, "Days since harvest")
                .required("storageCondition", storageCondition, "Storage condition")
                .required("quantity", quantity, "Quantity")
                .positive("quantity", quantity, "Quantity");
        if (moisturePercent != null) {
            v.check(moisturePercent.compareTo(moistureLow) >= 0 && moisturePercent.compareTo(moistureHigh) <= 0,
                            "moisturePercent", "Enter moisture between " + plain(moistureLow) + " and "
                                    + plain(moistureHigh) + "%.")
                    .check(moisturePercent.scale() <= 2, "moisturePercent", "Use at most two decimal places.");
        }
        if (daysSinceHarvest != null) {
            v.check(daysSinceHarvest >= 0 && daysSinceHarvest <= rules.maxDaysSinceHarvest(), "daysSinceHarvest",
                    "Enter 0 to " + rules.maxDaysSinceHarvest() + " days.");
        }
        if (storageCondition != null && !storageCondition.isBlank()) {
            v.check(rules.storageMapping().containsKey(storageCondition.trim()), "storageCondition",
                    "Choose one of the listed storage conditions.");
        }
        if (quantity != null) {
            v.check(quantity.scale() <= Quantity.SCALE, "quantity", "Use at most two decimal places.");
        }
        v.throwIfInvalid();
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
