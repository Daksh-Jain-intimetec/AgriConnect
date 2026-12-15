package com.agriconnect.shared.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void multiplyingARateByAQuantityRoundsHalfUpToPaise() {
        Money rate = Money.of("2275.50");
        Quantity quantity = Quantity.of("12.35");

        Money gross = rate.times(quantity);

        assertEquals(Money.of("28102.43"), gross); // 28102.425 rounds up
    }

    @Test
    void percentageDeductionIsCalculatedWithoutFloatingPointError() {
        Money gross = Money.of("10000.00");

        Money deduction = gross.percent(new BigDecimal("1.5"));

        assertEquals(Money.of("150.00"), deduction);
    }

    @Test
    void equalAmountsWithDifferentScalesAreEqual() {
        assertEquals(Money.of("10"), Money.of("10.00"));
        assertEquals(Money.of("10").hashCode(), Money.of("10.00").hashCode());
    }

    @Test
    void subtractingMoreThanTheAmountProducesANegativeValue() {
        assertTrue(Money.of("5").minus(Money.of("6")).isNegative());
    }
}
