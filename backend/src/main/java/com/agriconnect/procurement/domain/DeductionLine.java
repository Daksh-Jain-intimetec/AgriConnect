package com.agriconnect.procurement.domain;

import com.agriconnect.centre.domain.DeductionType;
import com.agriconnect.shared.domain.Money;
import java.math.BigDecimal;

/** One configured deduction as it was applied to one procurement, kept as part of the snapshot (FR-8.6). */
public record DeductionLine(String code, String label, DeductionType type, BigDecimal value, Money amount) {
}
