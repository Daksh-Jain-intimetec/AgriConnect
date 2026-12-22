package com.agriconnect.advisor.domain;

import java.math.BigDecimal;

/** How long farmers have waited, historically, for a weekday and time window (section 10.2 slot ranking). */
public enum WaitBand {
    LOW, MEDIUM, HIGH, UNKNOWN;

    public static WaitBand of(Double averageMinutes, RuleSet rules) {
        if (averageMinutes == null) {
            return UNKNOWN;
        }
        if (averageMinutes >= rules.waitHighMinutes()) {
            return HIGH;
        }
        return averageMinutes >= rules.waitMediumMinutes() ? MEDIUM : LOW;
    }

    public BigDecimal penalty(RuleSet rules) {
        return switch (this) {
            case HIGH -> rules.penaltyHigh();
            case MEDIUM -> rules.penaltyMedium();
            case LOW, UNKNOWN -> BigDecimal.ZERO;
        };
    }
}
