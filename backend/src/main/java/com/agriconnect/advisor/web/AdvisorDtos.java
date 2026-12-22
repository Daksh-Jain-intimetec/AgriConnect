package com.agriconnect.advisor.web;

import com.agriconnect.advisor.application.ReadinessService.AssessmentView;
import com.agriconnect.advisor.domain.Assessment;
import com.agriconnect.advisor.domain.FactorScore;
import com.agriconnect.advisor.domain.RankedSlot;
import com.agriconnect.advisor.domain.RuleSet;
import com.agriconnect.slot.domain.Slot;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class AdvisorDtos {

    /** Shown with every advisor result (FR-12.5, section 11.6). */
    public static final String DISCLAIMER = "This is an estimate from past inspections and the centre's configured "
            + "rules, not a decision. The officer decides at inspection. Booking is always your choice.";

    private AdvisorDtos() {
    }

    public record AssessRequest(Long centreId, Long cropId, BigDecimal moisturePercent, Integer daysSinceHarvest,
                                String storageCondition, BigDecimal quantity) {
    }

    public record FactorView(String code, String label, int weight, BigDecimal points, String effect,
                             String explanation, String action, boolean top) {
        static FactorView from(FactorScore f, List<String> top) {
            return new FactorView(f.code(), f.label(), f.weight(), f.points(), f.effect().name(), f.explanation(),
                    f.action(), top.contains(f.code()));
        }
    }

    public record RankedSlotView(int rank, long slotId, LocalDate date, LocalTime startTime, LocalTime endTime,
                                 BigDecimal remaining, BigDecimal combinedScore, BigDecimal readinessFit,
                                 BigDecimal capacityFactor, BigDecimal congestionPenalty, String waitBand,
                                 int daysSinceHarvestAtArrival, String note, boolean stillBookable) {
        static RankedSlotView from(RankedSlot r, Slot slot) {
            return new RankedSlotView(r.rank(), r.slotId(), slot == null ? null : slot.date(),
                    slot == null ? null : slot.startTime(), slot == null ? null : slot.endTime(),
                    slot == null ? null : slot.remaining().value(), r.combinedScore(), r.readinessFit(),
                    r.capacityFactor(), r.congestionPenalty(), r.waitBand().name(), r.daysSinceHarvestAtArrival(),
                    r.note(), slot != null && slot.status() == com.agriconnect.slot.domain.SlotStatus.OPEN);
        }
    }

    public record AssessmentResponse(long id, long centreId, long cropId, String cropName, String unit,
                                     int ruleSetVersion, BigDecimal moisturePercent, int daysSinceHarvest,
                                     String storageCondition, BigDecimal quantity, int score, String band,
                                     boolean lowConfidence, String moistureBand, int evidenceSamples,
                                     BigDecimal evidenceLowerBound, List<FactorView> factors, List<String> actions,
                                     List<RankedSlotView> rankedSlots, Long bookingId, Instant createdAt,
                                     boolean estimate, String disclaimer) {
        public static AssessmentResponse from(AssessmentView view) {
            Assessment a = view.assessment();
            var r = a.result();
            Map<Long, Slot> slots = view.slots();
            return new AssessmentResponse(a.id(), a.centreId(), a.cropId(), view.crop().name(),
                    view.crop().unit().name(), a.ruleSetVersion(), a.moisturePercent(), a.daysSinceHarvest(),
                    a.storageCondition(), a.quantity().value(), r.score(), r.band().name(), r.lowConfidence(),
                    r.moistureBand().name(), r.evidence().samples(), r.evidence().lowerBound(),
                    r.factors().stream().map(f -> FactorView.from(f, r.topFactors())).toList(), r.actions(),
                    a.rankedSlots().stream().map(s -> RankedSlotView.from(s, slots.get(s.slotId()))).toList(),
                    a.bookingId(), a.createdAt(), true, DISCLAIMER);
        }
    }

    /** A short list entry for the farmer's earlier checks and the dashboard. */
    public record AssessmentSummary(long id, long centreId, long cropId, int score, String band, boolean lowConfidence,
                                    int ruleSetVersion, Long bookingId, Instant createdAt) {
        public static AssessmentSummary from(Assessment a) {
            return new AssessmentSummary(a.id(), a.centreId(), a.cropId(), a.result().score(), a.result().band().name(),
                    a.result().lowConfidence(), a.ruleSetVersion(), a.bookingId(), a.createdAt());
        }
    }

    /** FR-13.10: what officers and managers see beside a booking. Advisory only. */
    public record ReadinessNote(long assessmentId, int score, String band, boolean lowConfidence, int ruleSetVersion,
                                int evidenceSamples, String moistureBand, List<String> topFactors,
                                Instant createdAt, String disclaimer) {
        public static ReadinessNote from(Assessment a) {
            var r = a.result();
            List<String> top = r.factors().stream().filter(f -> r.topFactors().contains(f.code()))
                    .map(f -> (f.effect().name().equals("NEGATIVE") ? "(-) " : f.effect().name().equals("POSITIVE")
                            ? "(+) " : "") + f.label() + ": " + f.explanation())
                    .toList();
            return new ReadinessNote(a.id(), r.score(), r.band().name(), r.lowConfidence(), a.ruleSetVersion(),
                    r.evidence().samples(), r.moistureBand().name(), top, a.createdAt(),
                    "The farmer's own estimate before the visit. The inspection decision is yours.");
        }
    }

    public record ReadinessOptions(long cropId, boolean available, String reason, Integer ruleSetVersion,
                                   List<String> storageConditions, BigDecimal moistureMin, BigDecimal moistureMax,
                                   BigDecimal targetMoistureMin, BigDecimal targetMoistureMax,
                                   Integer maxDaysSinceHarvest) {
    }

    public record RuleSetView(long id, long cropId, int version, BigDecimal moistureMin, BigDecimal moistureMax,
                              BigDecimal moistureZeroLimit, int freshDays, int staleDays, int maxDaysSinceHarvest,
                              int weightMoisture, int weightFreshness, int weightStorage, int weightEvidence,
                              Map<String, BigDecimal> storageMapping, int minEvidenceSamples, int likelyThreshold,
                              int unlikelyThreshold, int waitMediumMinutes, int waitHighMinutes,
                              BigDecimal penaltyMedium, BigDecimal penaltyHigh, String notes, boolean active,
                              Instant createdAt, Instant activatedAt) {
        public static RuleSetView from(RuleSet r) {
            var w = r.weights();
            return new RuleSetView(r.id(), r.cropId(), r.version(), r.moistureMin(), r.moistureMax(),
                    r.moistureZeroLimit(), r.freshDays(), r.staleDays(), r.maxDaysSinceHarvest(), w.moisture(),
                    w.freshness(), w.storage(), w.evidence(), r.storageMapping(), r.minEvidenceSamples(),
                    r.likelyThreshold(), r.unlikelyThreshold(), r.waitMediumMinutes(), r.waitHighMinutes(),
                    r.penaltyMedium(), r.penaltyHigh(), r.notes(), r.active(), r.createdAt(), r.activatedAt());
        }
    }

    public record RuleSetRequest(BigDecimal moistureMin, BigDecimal moistureMax, BigDecimal moistureZeroLimit,
                                 Integer freshDays, Integer staleDays, Integer maxDaysSinceHarvest,
                                 Integer weightMoisture, Integer weightFreshness, Integer weightStorage,
                                 Integer weightEvidence, Map<String, BigDecimal> storageMapping,
                                 Integer minEvidenceSamples, Integer likelyThreshold, Integer unlikelyThreshold,
                                 Integer waitMediumMinutes, Integer waitHighMinutes, BigDecimal penaltyMedium,
                                 BigDecimal penaltyHigh, String notes, boolean activate) {
        public com.agriconnect.advisor.domain.RuleSetTerms terms() {
            return new com.agriconnect.advisor.domain.RuleSetTerms(moistureMin, moistureMax, moistureZeroLimit,
                    freshDays, staleDays, maxDaysSinceHarvest, weightMoisture, weightFreshness, weightStorage,
                    weightEvidence, storageMapping, minEvidenceSamples, likelyThreshold, unlikelyThreshold,
                    waitMediumMinutes, waitHighMinutes, penaltyMedium, penaltyHigh, notes);
        }
    }

    public record ReasonRequest(String reason) {
    }

    public record GateChangeRequest(boolean disabled, String reason) {
    }

    public record CentreGateView(long centreId, String code, String name, boolean active, AiStatusView ai,
                                 boolean adminDisabled) {
    }
}
