package com.agriconnect.advisor.persistence;

import com.agriconnect.advisor.domain.RuleSet;
import com.agriconnect.advisor.domain.RuleSetRepository;
import com.agriconnect.advisor.domain.Weights;
import com.agriconnect.shared.persistence.JsonCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaRuleSetRepository implements RuleSetRepository {

    private static final TypeReference<LinkedHashMap<String, BigDecimal>> MAPPING = new TypeReference<>() { };

    private final RuleSetJpaRepository jpa;
    private final JsonCodec json;
    private final Clock clock;

    public JpaRuleSetRepository(RuleSetJpaRepository jpa, JsonCodec json, Clock clock) {
        this.jpa = jpa;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public Optional<RuleSet> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<RuleSet> findActive(long cropId) {
        return jpa.findByCropIdAndActiveTrue(cropId).map(this::toDomain);
    }

    @Override
    public List<RuleSet> findByCrop(long cropId) {
        return jpa.findByCropIdOrderByVersionNumberDesc(cropId).stream().map(this::toDomain).toList();
    }

    @Override
    public int maxVersion(long cropId) {
        return jpa.maxVersion(cropId);
    }

    @Override
    public RuleSet create(RuleSet r) {
        var w = r.weights();
        return toDomain(jpa.saveAndFlush(new RuleSetEntity(r.cropId(), r.version(), r.moistureMin(), r.moistureMax(),
                r.moistureZeroLimit(), r.freshDays(), r.staleDays(), r.maxDaysSinceHarvest(), w.moisture(),
                w.freshness(), w.storage(), w.evidence(), json.write(r.storageMapping()), r.minEvidenceSamples(),
                r.likelyThreshold(), r.unlikelyThreshold(), r.waitMediumMinutes(), r.waitHighMinutes(),
                r.penaltyMedium(), r.penaltyHigh(), r.notes(), r.createdBy(), local(r.createdAt()))));
    }

    @Override
    public void activate(RuleSet ruleSet, Instant now) {
        jpa.deactivateCrop(ruleSet.cropId());
        jpa.activate(ruleSet.id(), local(now));
    }

    @Override
    public void deactivate(RuleSet ruleSet) {
        jpa.deactivateCrop(ruleSet.cropId());
    }

    private RuleSet toDomain(RuleSetEntity e) {
        return new RuleSet(e.getId(), e.getCropId(), e.getVersionNumber(), e.getMoistureMin(), e.getMoistureMax(),
                e.getMoistureZeroLimit(), e.getFreshDays(), e.getStaleDays(), e.getMaxDaysSinceHarvest(),
                new Weights(e.getWeightMoisture(), e.getWeightFreshness(), e.getWeightStorage(), e.getWeightEvidence()),
                bestFirst(json.read(e.getStorageMapping(), MAPPING, new LinkedHashMap<>())), e.getMinEvidenceSamples(),
                e.getLikelyThreshold(), e.getUnlikelyThreshold(), e.getWaitMediumMinutes(), e.getWaitHighMinutes(),
                e.getPenaltyMedium(), e.getPenaltyHigh(), e.getNotes(), e.isActive(), e.getCreatedBy(),
                instant(e.getCreatedAt()), instant(e.getActivatedAt()));
    }

    /** MySQL reorders JSON object keys, so categories are listed best value first, then by name. */
    private static LinkedHashMap<String, BigDecimal> bestFirst(LinkedHashMap<String, BigDecimal> mapping) {
        LinkedHashMap<String, BigDecimal> ordered = new LinkedHashMap<>();
        mapping.entrySet().stream()
                .sorted(java.util.Map.Entry.<String, BigDecimal>comparingByValue().reversed()
                        .thenComparing(java.util.Map.Entry.comparingByKey()))
                .forEach(e -> ordered.put(e.getKey(), e.getValue()));
        return ordered;
    }

    private LocalDateTime local(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime time) {
        return time == null ? null : time.atZone(clock.getZone()).toInstant();
    }
}
