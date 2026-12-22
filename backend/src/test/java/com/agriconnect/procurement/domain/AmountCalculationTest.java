package com.agriconnect.procurement.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.centre.domain.Deduction;
import com.agriconnect.centre.domain.DeductionType;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateTerms;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.Quantity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AmountCalculationTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 9);

    private static RateConfig rate(String perUnit, Deduction... deductions) {
        return RateConfig.propose(1, 1, new RateTerms(new BigDecimal(perUnit), List.of(deductions), DAY, null, 0), DAY);
    }

    @Test
    void grossIsQuantityTimesRate() {
        var calc = AmountCalculation.calculateNetAmount(Quantity.of("45"), rate("2275"));
        assertEquals(Money.of("102375.00"), calc.gross());
        assertEquals(Money.of("102375.00"), calc.net());
        assertEquals(0, calc.deductions().size());
    }

    @Test
    void percentAndPerUnitDeductionsAreItemised() {
        var calc = AmountCalculation.calculateNetAmount(Quantity.of("45"), rate("2275",
                new Deduction("MOIST", "Moisture cut", DeductionType.PERCENT, new BigDecimal("1.5")),
                new Deduction("HANDLING", "Handling", DeductionType.FIXED_PER_UNIT, new BigDecimal("12"))));
        assertEquals(Money.of("1535.63"), calc.deductions().get(0).amount());
        assertEquals(Money.of("540.00"), calc.deductions().get(1).amount());
        assertEquals(Money.of("2075.63"), calc.totalDeductions());
        assertEquals(Money.of("100299.37"), calc.net());
    }

    @Test
    void refusesDeductionsLargerThanTheGross() {
        var ex = assertThrows(ConflictException.class, () -> AmountCalculation.calculateNetAmount(Quantity.of("10"),
                rate("20", new Deduction("CUT", "Quality cut", DeductionType.PERCENT, new BigDecimal("60")),
                        new Deduction("FEE", "Fee", DeductionType.FIXED_PER_UNIT, new BigDecimal("15")))));
        assertEquals("DEDUCTIONS_EXCEED_AMOUNT", ex.code());
    }
}
