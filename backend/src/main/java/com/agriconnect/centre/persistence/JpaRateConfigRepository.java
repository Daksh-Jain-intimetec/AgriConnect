package com.agriconnect.centre.persistence;

import com.agriconnect.centre.domain.Deduction;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateConfigRepository;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.persistence.JsonCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaRateConfigRepository implements RateConfigRepository {

    private static final TypeReference<List<Deduction>> DEDUCTIONS = new TypeReference<>() { };

    private final RateConfigJpaRepository jpa;
    private final JsonCodec json;
    private final Clock clock;

    public JpaRateConfigRepository(RateConfigJpaRepository jpa, JsonCodec json, Clock clock) {
        this.jpa = jpa;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public Optional<RateConfig> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<RateConfig> findByCentreAndCrop(long centreId, long cropId) {
        return jpa.findByCentreIdAndCropId(centreId, cropId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<RateConfig> findByCentre(long centreId) {
        return jpa.findByCentreId(centreId).stream().map(this::toDomain).toList();
    }

    @Override
    public RateConfig save(RateConfig rate, long changedBy) {
        LocalDateTime now = LocalDateTime.now(clock);
        RateConfigEntity entity = rate.id() == null
                ? new RateConfigEntity(rate.centreId(), rate.cropId(), changedBy, now)
                : jpa.findById(rate.id()).orElseThrow(() -> new NotFoundException("Rate", rate.id()));
        entity.setRatePerUnit(rate.ratePerUnit());
        entity.setDeductions(json.write(rate.deductions()));
        entity.setEffectiveFrom(rate.effectiveFrom());
        entity.setEffectiveTo(rate.effectiveTo());
        entity.setPriority(rate.priority());
        entity.setActive(rate.active());
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    private RateConfig toDomain(RateConfigEntity e) {
        return new RateConfig(e.getId(), e.getCentreId(), e.getCropId(), e.getRatePerUnit(),
                json.read(e.getDeductions(), DEDUCTIONS, List.of()), e.getEffectiveFrom(), e.getEffectiveTo(),
                e.getPriority(), e.isActive());
    }
}
