package com.agriconnect.procurement.domain;

import com.agriconnect.centre.domain.Deduction;
import com.agriconnect.centre.domain.DeductionType;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.Quantity;
import java.util.ArrayList;
import java.util.List;

/**
 * The payable amount for an approved quantity at one rate (FR-8.4, FR-8.5). Only the deductions configured on the
 * rate are applied; nothing is assumed. Every step uses {@link Money}, so rounding is HALF_UP to the paisa.
 */
public record AmountCalculation(Quantity quantity, Money ratePerUnit, Money gross, List<DeductionLine> deductions,
                                Money totalDeductions, Money net) {

    public AmountCalculation {
        deductions = List.copyOf(deductions);
    }

    public static AmountCalculation calculateNetAmount(Quantity quantity, RateConfig rate) {
        Money ratePerUnit = rate.rate();
        Money gross = ratePerUnit.times(quantity);
        List<DeductionLine> lines = new ArrayList<>();
        Money total = Money.ZERO;
        for (Deduction deduction : rate.deductions()) {
            Money amount = deductionAmount(deduction, gross, quantity);
            lines.add(new DeductionLine(deduction.code(), deduction.label(), deduction.type(), deduction.value(), amount));
            total = total.plus(amount);
        }
        Money net = gross.minus(total);
        if (net.isNegative()) {
            throw new ConflictException("DEDUCTIONS_EXCEED_AMOUNT", "The configured deductions (" + total
                    + ") are more than the gross amount (" + gross + "). Ask for the rate's deductions to be corrected.");
        }
        return new AmountCalculation(quantity, ratePerUnit, gross, lines, total, net);
    }

    private static Money deductionAmount(Deduction deduction, Money gross, Quantity quantity) {
        return deduction.type() == DeductionType.PERCENT
                ? gross.percent(deduction.value())
                : Money.of(deduction.value()).times(quantity);
    }
}
