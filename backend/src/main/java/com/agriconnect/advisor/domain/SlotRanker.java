package com.agriconnect.advisor.domain;

import com.agriconnect.shared.domain.Quantity;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ranks bookable slots (FR-13.6): readiness fit on the arrival date, multiplied by a capacity factor (remaining
 * capacity divided by the requested quantity, capped at 1), minus the congestion penalty for the slot's historical
 * wait band. Moisture is assumed unchanged until arrival; only days since harvest move with the date.
 */
public final class SlotRanker {

    public static final int MAX_RANKED = 10;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ReadinessAdvisor advisor;

    public SlotRanker(ReadinessAdvisor advisor) {
        this.advisor = advisor;
    }

    public List<RankedSlot> rank(ScoringContext context, Quantity requested, LocalDate today,
                                 List<SlotCandidate> candidates) {
        List<Scored> scored = new ArrayList<>();
        for (SlotCandidate slot : candidates) {
            int days = context.daysSinceHarvest() + (int) ChronoUnit.DAYS.between(today, slot.date());
            BigDecimal fit = BigDecimal.valueOf(advisor.assess(context.withDays(days)).score())
                    .divide(HUNDRED, 4, RoundingMode.HALF_UP);
            BigDecimal capacity = requested.isZero() ? BigDecimal.ONE
                    : slot.remaining().value().divide(requested.value(), MathContext.DECIMAL64).min(BigDecimal.ONE)
                    .setScale(4, RoundingMode.HALF_UP);
            BigDecimal penalty = slot.waitBand().penalty(context.rules());
            BigDecimal combined = fit.multiply(capacity).subtract(penalty).max(BigDecimal.ZERO).multiply(HUNDRED)
                    .setScale(2, RoundingMode.HALF_UP);
            scored.add(new Scored(slot, combined, fit, capacity, penalty, days));
        }
        scored.sort(Comparator.comparing(Scored::combined).reversed()
                .thenComparing(s -> s.slot().date()).thenComparing(s -> s.slot().start())
                .thenComparingLong(s -> s.slot().slotId()));
        List<RankedSlot> ranked = new ArrayList<>();
        for (int i = 0; i < scored.size() && i < MAX_RANKED; i++) {
            Scored s = scored.get(i);
            ranked.add(new RankedSlot(s.slot().slotId(), i + 1, s.combined(), s.fit(), s.capacity(), s.penalty(),
                    s.slot().waitBand(), s.days(), note(s, requested)));
        }
        return ranked;
    }

    private static String note(Scored s, Quantity requested) {
        String capacity = s.capacity().compareTo(BigDecimal.ONE) >= 0 ? "ample capacity"
                : "only " + s.slot().remaining() + " of your " + requested + " fits";
        String wait = switch (s.slot().waitBand()) {
            case LOW -> "low historic wait";
            case MEDIUM -> "medium historic wait";
            case HIGH -> "high historic wait";
            case UNKNOWN -> "no wait history yet";
        };
        return capacity + ", " + wait + ", " + s.days() + " days since harvest on arrival";
    }

    private record Scored(SlotCandidate slot, BigDecimal combined, BigDecimal fit, BigDecimal capacity,
                          BigDecimal penalty, int days) {
    }
}
