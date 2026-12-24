package com.agriconnect.requirement.persistence;

import com.agriconnect.requirement.domain.CropRequirement;
import com.agriconnect.requirement.domain.CropRequirementRepository;
import com.agriconnect.requirement.domain.RequirementStatus;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCropRequirementRepository implements CropRequirementRepository {


    private final CropRequirementJpaRepository jpa;
    private final Clock clock;

    public JpaCropRequirementRepository(CropRequirementJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<CropRequirement> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<CropRequirement> findByCentres(Collection<Long> centreIds, boolean currentOnly, LocalDate today) {
        if (centreIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByCentres(centreIds, currentOnly, today).stream().map(this::toDomain).toList();
    }

    @Override
    public List<CropRequirement> findCurrentInDistrict(long districtId, LocalDate today) {
        return jpa.findCurrentInDistrict(districtId, today).stream().map(this::toDomain).toList();
    }

    @Override
    public CropRequirement save(CropRequirement r) {
        CropRequirementEntity entity = r.id() == null
                ? new CropRequirementEntity(r.centreId(), r.cropId(), r.quantity(), r.neededFrom(), r.neededTo(),
                        r.note(), r.createdBy(), local(r.createdAt()))
                : jpa.findById(r.id()).orElseThrow(() -> new NotFoundException("Crop requirement", r.id()));
        entity.setStatus(r.status().name());
        entity.setFarmersNotified(r.farmersNotified());
        entity.setClosedBy(r.closedBy());
        entity.setClosedAt(r.closedAt() == null ? null : local(r.closedAt()));
        return toDomain(jpa.save(entity));
    }

    private LocalDateTime local(Instant instant) {
        return LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private CropRequirement toDomain(CropRequirementEntity e) {
        return new CropRequirement(e.getId(), e.getCentreId(), e.getCropId(), e.getQuantity(), e.getNeededFrom(),
                e.getNeededTo(), e.getNote(), RequirementStatus.valueOf(e.getStatus()), e.getFarmersNotified(),
                e.getCreatedBy(), e.getCreatedAt().atZone(clock.getZone()).toInstant(), e.getClosedBy(),
                e.getClosedAt() == null ? null : e.getClosedAt().atZone(clock.getZone()).toInstant());
    }
}
