package com.agriconnect.crop.persistence;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCropRepository implements CropRepository {

    private final CropJpaRepository jpa;

    public JpaCropRepository(CropJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Crop> findAllActive() {
        return jpa.findByActiveTrueOrderByNameAsc().stream().map(JpaCropRepository::toDomain).toList();
    }

    @Override
    public Optional<Crop> findById(long id) {
        return jpa.findById(id).map(JpaCropRepository::toDomain);
    }

    private static Crop toDomain(CropEntity e) {
        return new Crop(e.getId(), e.getCode(), e.getName(), e.getUnit(), e.isActive());
    }
}
