package com.agriconnect.centre.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A date-effective procurement rate for one crop at one centre (FR-3.4). effectiveTo is inclusive; null means
 * open-ended. Once a rate has started it is history: only its end date can change, and a new price needs a new
 * rate. Procurements copy the rate at approval time, so later changes never alter past payments.
 */
public record RateConfig(Long id, long centreId, long cropId, BigDecimal ratePerUnit, List<Deduction> deductions,
                         LocalDate effectiveFrom, LocalDate effectiveTo, int priority, boolean active) {

    public static final int MAX_PRIORITY = 100;
    public static final int MAX_DEDUCTIONS = 10;
    private static final BigDecimal MAX_RATE = new BigDecimal("1000000");

    public RateConfig {
        deductions = deductions == null ? List.of() : List.copyOf(deductions);
    }

    public static RateConfig propose(long centreId, long cropId, RateTerms terms, LocalDate today) {
        validate(terms, today);
        return new RateConfig(null, centreId, cropId, terms.ratePerUnit(), normalise(terms.deductions()),
                terms.effectiveFrom(), terms.effectiveTo(), priorityOf(terms), true);
    }

    /** Applies an edit. Before the start date everything can change; afterwards only the end date. */
    public RateConfig revise(RateTerms terms, LocalDate today) {
        requireNotCancelled();
        if (!hasStarted(today)) {
            validate(terms, today);
            return new RateConfig(id, centreId, cropId, terms.ratePerUnit(), normalise(terms.deductions()),
                    terms.effectiveFrom(), terms.effectiveTo(), priorityOf(terms), true);
        }
        boolean onlyEndDateChanged = sameAmount(ratePerUnit, terms.ratePerUnit())
                && effectiveFrom.equals(terms.effectiveFrom())
                && priority == priorityOf(terms)
                && sameDeductions(terms.deductions());
        if (!onlyEndDateChanged) {
            throw new ConflictException("RATE_IN_EFFECT", "This rate is already in effect, so only its end date can "
                    + "change. To change the price, set an end date here and add a new rate.");
        }
        LocalDate newEnd = terms.effectiveTo();
        if (newEnd != null && newEnd.isBefore(today)) {
            throw ValidationException.single("effectiveTo", "A rate in effect can only end today or later.");
        }
        if (newEnd != null && newEnd.isBefore(effectiveFrom)) {
            throw ValidationException.single("effectiveTo", "End date cannot be before the start date.");
        }
        return new RateConfig(id, centreId, cropId, ratePerUnit, deductions, effectiveFrom, newEnd, priority, true);
    }

    /** Withdraws a rate that has not started yet. A rate in effect must be ended instead, to keep history. */
    public RateConfig cancel(LocalDate today) {
        requireNotCancelled();
        if (hasStarted(today)) {
            throw new ConflictException("RATE_IN_EFFECT",
                    "This rate is already in effect and cannot be cancelled. Set an end date instead.");
        }
        return new RateConfig(id, centreId, cropId, ratePerUnit, deductions, effectiveFrom, effectiveTo, priority,
                false);
    }

    public boolean hasStarted(LocalDate today) {
        return !effectiveFrom.isAfter(today);
    }

    public boolean covers(LocalDate date) {
        return active && !date.isBefore(effectiveFrom) && (effectiveTo == null || !date.isAfter(effectiveTo));
    }

    public boolean overlaps(RateConfig other) {
        LocalDate thisEnd = effectiveTo == null ? LocalDate.MAX : effectiveTo;
        LocalDate otherEnd = other.effectiveTo == null ? LocalDate.MAX : other.effectiveTo;
        return !effectiveFrom.isAfter(otherEnd) && !other.effectiveFrom.isAfter(thisEnd);
    }

    public RateStatus status(LocalDate today) {
        if (!active) {
            return RateStatus.CANCELLED;
        }
        if (effectiveFrom.isAfter(today)) {
            return RateStatus.SCHEDULED;
        }
        return effectiveTo != null && effectiveTo.isBefore(today) ? RateStatus.ENDED : RateStatus.CURRENT;
    }

    public Money rate() {
        return Money.of(ratePerUnit);
    }

    private void requireNotCancelled() {
        if (!active) {
            throw new ConflictException("RATE_CANCELLED", "This rate was cancelled and can no longer be changed.");
        }
    }

    private boolean sameDeductions(List<Deduction> other) {
        List<Deduction> proposed = other == null ? List.of() : other;
        if (proposed.size() != deductions.size()) {
            return false;
        }
        for (int i = 0; i < proposed.size(); i++) {
            Deduction a = deductions.get(i);
            Deduction b = proposed.get(i);
            if (b == null || !Objects.equals(a.code(), trim(b.code())) || a.type() != b.type()
                    || !sameAmount(a.value(), b.value())) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameAmount(BigDecimal a, BigDecimal b) {
        return a != null && b != null && a.compareTo(b) == 0;
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static int priorityOf(RateTerms terms) {
        return terms.priority() == null ? 0 : terms.priority();
    }

    private static void validate(RateTerms terms, LocalDate today) {
        BigDecimal rate = terms.ratePerUnit();
        Validator validator = new Validator()
                .required("ratePerUnit", rate, "Rate per unit")
                .positive("ratePerUnit", rate, "Rate per unit")
                .check(rate == null || rate.compareTo(MAX_RATE) <= 0, "ratePerUnit", "Rate looks too large.")
                .check(rate == null || rate.scale() <= 2, "ratePerUnit", "Use at most two decimal places.")
                .required("effectiveFrom", terms.effectiveFrom(), "Effective from")
                .check(terms.effectiveFrom() == null || !terms.effectiveFrom().isBefore(today), "effectiveFrom",
                        "A new or scheduled rate cannot start in the past.")
                .check(terms.effectiveFrom() == null || terms.effectiveTo() == null
                                || !terms.effectiveTo().isBefore(terms.effectiveFrom()), "effectiveTo",
                        "End date cannot be before the start date.")
                .check(terms.priority() == null || (terms.priority() >= 0 && terms.priority() <= MAX_PRIORITY),
                        "priority", "Priority must be between 0 and " + MAX_PRIORITY + ".")
                .check(terms.deductions().size() <= MAX_DEDUCTIONS, "deductions",
                        "A rate can have at most " + MAX_DEDUCTIONS + " deductions.");
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < terms.deductions().size(); i++) {
            Deduction deduction = terms.deductions().get(i);
            if (deduction == null) {
                validator.check(false, "deductions[" + i + "].code", "Deduction code is required.");
                continue;
            }
            deduction.validate(validator, i, rate);
            if (deduction.code() != null && !deduction.code().isBlank() && !codes.add(deduction.code().trim())) {
                validator.check(false, "deductions[" + i + "].code", "Each deduction code must be unique.");
            }
        }
        validator.throwIfInvalid();
    }

    private static List<Deduction> normalise(List<Deduction> deductions) {
        return deductions.stream().map(Deduction::normalised).toList();
    }
}
