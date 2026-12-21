package com.agriconnect.centre.persistence;

import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCentreCropRepository implements CentreCropRepository {

    private final CentreCropJpaRepository jpa;
    private final Clock clock;

    public JpaCentreCropRepository(CentreCropJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public List<CentreCrop> findByCentre(long centreId) {
        return jpa.findByCentreId(centreId).stream().map(JpaCentreCropRepository::toDomain).toList();
    }

    @Override
    public Optional<CentreCrop> find(long centreId, long cropId) {
        return jpa.findByCentreIdAndCropId(centreId, cropId).map(JpaCentreCropRepository::toDomain);
    }

    @Override
    public List<CentreCrop> findAcceptingCrop(long cropId) {
        return jpa.findByCropIdAndAcceptingTrue(cropId).stream().map(JpaCentreCropRepository::toDomain).toList();
    }

    @Override
    public CentreCrop lock(long centreId, long cropId) {
        Optional<CentreCropEntity> locked = jpa.lockByCentreIdAndCropId(centreId, cropId);
        if (locked.isPresent()) {
            return toDomain(locked.get());
        }
        // First rate or acceptance for this pair: insert the row (a concurrent insert fails on the unique key),
        // then lock it like any other.
        jpa.saveAndFlush(new CentreCropEntity(centreId, cropId, LocalDateTime.now(clock)));
        return jpa.lockByCentreIdAndCropId(centreId, cropId).map(JpaCentreCropRepository::toDomain)
                .orElseThrow(() -> new IllegalStateException("Centre crop row vanished after insert"));
    }

    @Override
    public CentreCrop save(CentreCrop centreCrop, long changedBy) {
        LocalDateTime now = LocalDateTime.now(clock);
        CentreCropEntity entity = centreCrop.id() == null
                ? new CentreCropEntity(centreCrop.centreId(), centreCrop.cropId(), now)
                : jpa.findById(centreCrop.id()).orElseThrow(() -> new NotFoundException("Centre crop", centreCrop.id()));
        entity.setAccepting(centreCrop.accepting());
        entity.setUpdatedBy(changedBy);
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    private static CentreCrop toDomain(CentreCropEntity e) {
        return new CentreCrop(e.getId(), e.getCentreId(), e.getCropId(), e.isAccepting());
    }
}
