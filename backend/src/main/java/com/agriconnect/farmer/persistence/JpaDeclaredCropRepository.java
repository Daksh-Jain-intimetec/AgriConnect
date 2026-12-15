package com.agriconnect.farmer.persistence;

import com.agriconnect.farmer.domain.DeclaredCrop;
import com.agriconnect.farmer.domain.DeclaredCropRepository;
import com.agriconnect.farmer.domain.Season;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaDeclaredCropRepository implements DeclaredCropRepository {

    private final FarmerCropJpaRepository jpa;
    private final Clock clock;

    public JpaDeclaredCropRepository(FarmerCropJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public List<DeclaredCrop> findActiveByFarmer(long farmerId) {
        return jpa.findByFarmerIdAndActiveTrueOrderByIdAsc(farmerId).stream()
                .map(JpaDeclaredCropRepository::toDomain).toList();
    }

    @Override
    public Optional<DeclaredCrop> findById(long id) {
        return jpa.findById(id).map(JpaDeclaredCropRepository::toDomain);
    }

    @Override
    public DeclaredCrop save(DeclaredCrop crop) {
        FarmerCropEntity entity = crop.id() == null
                ? new FarmerCropEntity(crop.farmerId(), LocalDateTime.now(clock))
                : jpa.findById(crop.id()).orElseThrow(() -> new NotFoundException("Crop declaration", crop.id()));
        entity.setCropId(crop.cropId());
        entity.setSeason(crop.season().name());
        entity.setAreaAcres(crop.areaAcres());
        entity.setActive(crop.active());
        return toDomain(jpa.save(entity));
    }

    private static DeclaredCrop toDomain(FarmerCropEntity e) {
        return new DeclaredCrop(e.getId(), e.getFarmerId(), e.getCropId(), Season.valueOf(e.getSeason()),
                e.getAreaAcres(), e.isActive());
    }
}
