package com.agriconnect.advisor.persistence;

import com.agriconnect.advisor.domain.AcceptanceBand;
import com.agriconnect.advisor.domain.Assessment;
import com.agriconnect.advisor.domain.AssessmentRepository;
import com.agriconnect.advisor.domain.Effect;
import com.agriconnect.advisor.domain.Evidence;
import com.agriconnect.advisor.domain.FactorScore;
import com.agriconnect.advisor.domain.MoistureBand;
import com.agriconnect.advisor.domain.RankedSlot;
import com.agriconnect.advisor.domain.ReadinessResult;
import com.agriconnect.advisor.domain.WaitBand;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.persistence.JsonCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAssessmentRepository implements AssessmentRepository {

    private static final TypeReference<Breakdown> BREAKDOWN = new TypeReference<>() { };
    private static final TypeReference<SlotBreakdown> SLOT = new TypeReference<>() { };

    private final AssessmentJpaRepository jpa;
    private final SlotRankingJpaRepository rankings;
    private final JsonCodec json;
    private final Clock clock;

    public JpaAssessmentRepository(AssessmentJpaRepository jpa, SlotRankingJpaRepository rankings, JsonCodec json,
                                   Clock clock) {
        this.jpa = jpa;
        this.rankings = rankings;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public Assessment create(Assessment a) {
        ReadinessResult r = a.result();
        var breakdown = new Breakdown(a.ruleSetVersion(), r.evidence().successes(),
                r.factors().stream().map(f -> new StoredFactor(f.code(), f.label(), f.weight(), f.points(),
                        f.effect().name(), f.explanation(), f.action())).toList(), r.topFactors(), r.actions());
        AssessmentEntity saved = jpa.saveAndFlush(new AssessmentEntity(a.farmerId(), a.centreId(), a.cropId(),
                a.ruleSetId(), a.moisturePercent(), a.daysSinceHarvest(), a.storageCondition(), r.moistureBand().name(),
                a.quantity().value(), r.score(), r.band().name(), r.lowConfidence(), r.evidence().samples(),
                r.evidence().lowerBound(), json.write(breakdown), LocalDateTime.ofInstant(a.createdAt(), clock.getZone())));
        for (RankedSlot slot : a.rankedSlots()) {
            rankings.save(new SlotRankingEntity(saved.getId(), slot.slotId(), slot.rank(), slot.combinedScore(),
                    json.write(new SlotBreakdown(slot.readinessFit(), slot.capacityFactor(), slot.congestionPenalty(),
                            slot.waitBand().name(), slot.daysSinceHarvestAtArrival(), slot.note()))));
        }
        return toDomain(saved);
    }

    @Override
    public Optional<Assessment> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Assessment> findByBooking(long bookingId) {
        return jpa.findByBookingId(bookingId).map(this::toDomain);
    }

    @Override
    public Optional<Assessment> latestForFarmer(long farmerId) {
        return jpa.findFirstByFarmerIdOrderByCreatedAtDescIdDesc(farmerId).map(this::toDomain);
    }

    @Override
    public Page<Assessment> findByFarmer(long farmerId, PageRequest pageRequest) {
        var page = jpa.findByFarmerIdOrderByCreatedAtDescIdDesc(farmerId,
                org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size()));
        return new Page<>(page.getContent().stream().map(this::toDomainWithoutSlots).toList(), pageRequest.page(),
                pageRequest.size(), page.getTotalElements());
    }

    @Override
    public boolean linkBooking(long assessmentId, long bookingId) {
        return jpa.linkBooking(assessmentId, bookingId) == 1;
    }

    private Assessment toDomain(AssessmentEntity e) {
        List<RankedSlot> slots = rankings.findByAssessmentIdOrderByRankPositionAsc(e.getId()).stream().map(s -> {
            SlotBreakdown b = json.read(s.getFactorBreakdown(), SLOT, null);
            return new RankedSlot(s.getSlotId(), s.getRankPosition(), s.getCombinedScore(), b.readinessFit(),
                    b.capacityFactor(), b.congestionPenalty(), WaitBand.valueOf(b.waitBand()), b.daysAtArrival(),
                    b.note());
        }).toList();
        return build(e, slots);
    }

    private Assessment toDomainWithoutSlots(AssessmentEntity e) {
        return build(e, List.of());
    }

    private Assessment build(AssessmentEntity e, List<RankedSlot> slots) {
        Breakdown b = json.read(e.getFactorBreakdown(), BREAKDOWN, null);
        List<FactorScore> factors = b.factors().stream().map(f -> new FactorScore(f.code(), f.label(), f.weight(),
                f.points(), Effect.valueOf(f.effect()), f.explanation(), f.action())).toList();
        var evidence = new Evidence(e.getEvidenceSamples(), b.successes(), e.getEvidenceLowerBound());
        var result = new ReadinessResult(e.getScore(), AcceptanceBand.valueOf(e.getBand()), e.isLowConfidence(),
                MoistureBand.valueOf(e.getMoistureBand()), evidence, factors, b.topFactors(), b.actions());
        return new Assessment(e.getId(), e.getFarmerId(), e.getCentreId(), e.getCropId(), e.getRuleSetId(),
                b.ruleSetVersion(), e.getMoisturePercent(), e.getDaysSinceHarvest(), e.getStorageCondition(),
                Quantity.of(e.getDeclaredQty()), result, slots, e.getBookingId(),
                e.getCreatedAt().atZone(clock.getZone()).toInstant());
    }

    record Breakdown(int ruleSetVersion, int successes, List<StoredFactor> factors, List<String> topFactors,
                     List<String> actions) {
    }

    record StoredFactor(String code, String label, int weight, BigDecimal points, String effect, String explanation,
                        String action) {
    }

    record SlotBreakdown(BigDecimal readinessFit, BigDecimal capacityFactor, BigDecimal congestionPenalty,
                         String waitBand, int daysAtArrival, String note) {
    }
}
