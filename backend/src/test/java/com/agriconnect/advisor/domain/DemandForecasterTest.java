package com.agriconnect.advisor.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DemandForecasterTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    @Test
    void averagesTheSameWeekdayOverTheWindow() {
        Map<LocalDate, BigDecimal> history = new HashMap<>();
        history.put(TODAY.minusWeeks(1), new BigDecimal("100"));
        history.put(TODAY.minusWeeks(2), new BigDecimal("80"));
        history.put(TODAY.minusWeeks(3), new BigDecimal("60"));
        history.put(TODAY.minusWeeks(4), new BigDecimal("40"));
        history.put(TODAY.minusDays(1), new BigDecimal("999"));
        var forecast = new DemandForecaster(4).forecast(TODAY, 1, history);
        assertEquals(new BigDecimal("70.00"), forecast.get(0).quantity());
    }

    @Test
    void farDaysUseOnlyWeeksThatAreAlreadyKnown() {
        Map<LocalDate, BigDecimal> history = new HashMap<>();
        history.put(TODAY.minusWeeks(1), new BigDecimal("100"));
        history.put(TODAY.minusWeeks(2), new BigDecimal("100"));
        var forecaster = new DemandForecaster(2);
        // Two weeks ahead, the two known same-weekday dates are still the last two weeks.
        assertEquals(new BigDecimal("100.00"), forecaster.forecast(TODAY, 15, history).get(14).quantity());
    }

    @Test
    void steadyDemandHasNoError() {
        Map<LocalDate, BigDecimal> history = new HashMap<>();
        for (int i = 1; i <= 56; i++) {
            history.put(TODAY.minusDays(i), new BigDecimal("50"));
        }
        assertEquals(new BigDecimal("0.00"), new DemandForecaster(4).meanAbsoluteError(TODAY, history));
    }

    @Test
    void errorIsTheAverageMiss() {
        Map<LocalDate, BigDecimal> history = new HashMap<>();
        for (int i = 1; i <= 14; i++) {
            history.put(TODAY.minusDays(i), new BigDecimal(i <= 7 ? "70" : "50"));
        }
        // Each of the last 7 days was predicted as 50 and came in at 70.
        assertEquals(new BigDecimal("20.00"), new DemandForecaster(1).meanAbsoluteError(TODAY, history));
    }
}
