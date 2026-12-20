package com.agriconnect.centre.domain;

import com.agriconnect.shared.domain.ConflictException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * All rates for one centre and crop. Enforces FR-3.5: two active rates may overlap only when their priorities
 * differ, and on any date the highest-priority covering rate applies.
 */
public final class RateSchedule {

    private final List<RateConfig> rates;

    public RateSchedule(List<RateConfig> rates) {
        this.rates = List.copyOf(rates);
    }

    /** Throws if the candidate (new or edited) would clash with another active rate of the same priority. */
    public void requireNoConflict(RateConfig candidate) {
        if (!candidate.active()) {
            return;
        }
        rates.stream()
                .filter(RateConfig::active)
                .filter(other -> candidate.id() == null || !Objects.equals(candidate.id(), other.id()))
                .filter(other -> other.priority() == candidate.priority())
                .filter(other -> other.overlaps(candidate))
                .findFirst()
                .ifPresent(other -> {
                    throw new ConflictException("RATE_OVERLAP", "These dates overlap the rate from "
                            + other.effectiveFrom() + " to " + (other.effectiveTo() == null ? "open-ended"
                            : other.effectiveTo()) + ", which has the same priority (" + other.priority() + "). "
                            + "Change the dates, end the other rate first, or give one a higher priority.");
                });
    }

    /** The rate that applies on a date, if any. */
    public Optional<RateConfig> rateOn(LocalDate date) {
        return rates.stream()
                .filter(rate -> rate.covers(date))
                .max(Comparator.comparingInt(RateConfig::priority));
    }

    /** The next active rate that starts after today, if one is scheduled. */
    public Optional<RateConfig> nextScheduled(LocalDate today) {
        return rates.stream()
                .filter(RateConfig::active)
                .filter(rate -> rate.effectiveFrom().isAfter(today))
                .min(Comparator.comparing(RateConfig::effectiveFrom));
    }

    public List<RateConfig> newestFirst() {
        return rates.stream()
                .sorted(Comparator.comparing(RateConfig::effectiveFrom).reversed()
                        .thenComparing(RateConfig::priority, Comparator.reverseOrder()))
                .toList();
    }
}
