package com.agriconnect.centre.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class RateScheduleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    private static RateConfig rate(long id, String from, String to, int priority, String amount) {
        return new RateConfig(id, 1, 1, new BigDecimal(amount), List.of(), LocalDate.parse(from),
                to == null ? null : LocalDate.parse(to), priority, true);
    }

    private static RateTerms terms(String amount, String from, String to, Integer priority) {
        return new RateTerms(new BigDecimal(amount), List.of(), LocalDate.parse(from),
                to == null ? null : LocalDate.parse(to), priority);
    }

    @Test
    void overlappingRatesWithTheSamePriorityAreRejected() {
        var schedule = new RateSchedule(List.of(rate(1, "2026-12-01", null, 0, "2275")));
        var candidate = RateConfig.propose(1, 1, terms("2300", "2027-01-01", null, 0), TODAY);

        var ex = assertThrows(ConflictException.class, () -> schedule.requireNoConflict(candidate));
        assertEquals("RATE_OVERLAP", ex.code());
    }

    @Test
    void aHigherPriorityRateMayOverlapAndWinsOnItsDates() {
        var base = rate(1, "2026-12-01", null, 0, "2275");
        var bonus = RateConfig.propose(1, 1, terms("2400", "2026-12-20", "2026-12-31", 10), TODAY);
        var schedule = new RateSchedule(List.of(base));
        assertDoesNotThrow(() -> schedule.requireNoConflict(bonus));

        var both = new RateSchedule(List.of(base, bonus));
        assertEquals(new BigDecimal("2400"), both.rateOn(LocalDate.of(2026, 12, 25)).orElseThrow().ratePerUnit());
        assertEquals(new BigDecimal("2275"), both.rateOn(LocalDate.of(2027, 1, 1)).orElseThrow().ratePerUnit());
    }

    @Test
    void endDatesAreInclusiveAndBackToBackRatesDoNotOverlap() {
        var first = rate(1, "2026-12-01", "2026-12-31", 0, "2275");
        var second = RateConfig.propose(1, 1, terms("2300", "2027-01-01", null, 0), TODAY);

        assertDoesNotThrow(() -> new RateSchedule(List.of(first)).requireNoConflict(second));
        assertTrue(first.covers(LocalDate.of(2026, 12, 31)));
    }

    @Test
    void anEditIsNotComparedWithItself() {
        var scheduled = rate(1, "2027-01-01", null, 0, "2300");
        var edited = scheduled.revise(terms("2350", "2027-01-05", null, 0), TODAY);

        assertDoesNotThrow(() -> new RateSchedule(List.of(scheduled)).requireNoConflict(edited));
    }

    @Test
    void cancelledRatesNeitherBlockNorApply() {
        var cancelled = rate(1, "2027-01-01", null, 0, "2300").cancel(TODAY);
        var schedule = new RateSchedule(List.of(cancelled));

        assertDoesNotThrow(() -> schedule.requireNoConflict(RateConfig.propose(1, 1,
                terms("2310", "2027-01-01", null, 0), TODAY)));
        assertTrue(schedule.rateOn(LocalDate.of(2027, 1, 2)).isEmpty());
    }

    @Test
    void newRatesCannotStartInThePast() {
        var ex = assertThrows(ValidationException.class,
                () -> RateConfig.propose(1, 1, terms("2300", "2026-12-08", null, 0), TODAY));
        assertEquals("effectiveFrom", ex.fieldErrors().get(0).field());
    }

    @Test
    void aRateInEffectCanOnlyBeEnded() {
        var current = rate(1, "2026-12-01", null, 0, "2275");

        var ended = current.revise(terms("2275", "2026-12-01", "2026-12-15", 0), TODAY);
        assertEquals(LocalDate.of(2026, 12, 15), ended.effectiveTo());

        var priceChange = assertThrows(ConflictException.class,
                () -> current.revise(terms("2300", "2026-12-01", null, 0), TODAY));
        assertEquals("RATE_IN_EFFECT", priceChange.code());
        assertThrows(ValidationException.class,
                () -> current.revise(terms("2275", "2026-12-01", "2026-12-08", 0), TODAY));
        assertThrows(ConflictException.class, () -> current.cancel(TODAY));
    }

    @Test
    void statusFollowsTheCalendar() {
        assertEquals(RateStatus.CURRENT, rate(1, "2026-12-01", null, 0, "1").status(TODAY));
        assertEquals(RateStatus.SCHEDULED, rate(1, "2026-12-10", null, 0, "1").status(TODAY));
        assertEquals(RateStatus.ENDED, rate(1, "2026-11-01", "2026-12-08", 0, "1").status(TODAY));
    }

    @Test
    void deductionsAreChecked() {
        var bad = new RateTerms(new BigDecimal("100"), List.of(
                new Deduction("FEE", "Fee", DeductionType.PERCENT, new BigDecimal("120")),
                new Deduction("FEE", "Fee again", DeductionType.FIXED_PER_UNIT, new BigDecimal("150"))),
                LocalDate.parse("2026-12-10"), null, 0);

        var ex = assertThrows(ValidationException.class, () -> RateConfig.propose(1, 1, bad, TODAY));
        var fields = ex.fieldErrors().stream().map(e -> e.field()).toList();
        assertTrue(fields.containsAll(List.of("deductions[0].value", "deductions[1].value", "deductions[1].code")),
                fields::toString);
    }
}
