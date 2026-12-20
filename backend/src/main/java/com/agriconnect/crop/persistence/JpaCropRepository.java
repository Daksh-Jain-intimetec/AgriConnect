package com.agriconnect.crop.persistence;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.crop.domain.CropSearch;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.crop.domain.QualityParameter;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.persistence.JsonCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCropRepository implements CropRepository {

    private static final TypeReference<List<QualityParameter>> PARAMETERS = new TypeReference<>() { };

    private final CropJpaRepository jpa;
    private final JsonCodec json;
    private final Clock clock;

    public JpaCropRepository(CropJpaRepository jpa, JsonCodec json, Clock clock) {
        this.jpa = jpa;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public List<Crop> findAllActive() {
        return jpa.findByActiveTrueOrderByNameAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Crop> findAll() {
        return jpa.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Crop> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public boolean existsByCode(String code) {
        return jpa.existsByCode(Crop.normaliseCode(code));
    }

    @Override
    public Crop save(Crop crop) {
        LocalDateTime now = LocalDateTime.now(clock);
        CropEntity entity = crop.id() == null
                ? new CropEntity(crop.code(), crop.unit().name(), now)
                : jpa.findById(crop.id()).orElseThrow(() -> new NotFoundException("Crop", crop.id()));
        entity.setName(crop.name());
        entity.setQualityParameters(json.write(crop.qualityParameters()));
        entity.setActive(crop.active());
        entity.setUpdatedAt(now);
        return toDomain(jpa.save(entity));
    }

    @Override
    public Page<Crop> search(CropSearch search, PageRequest pageRequest) {
        String text = search.text() == null || search.text().isBlank()
                ? null : "%" + search.text().trim().toLowerCase(Locale.ROOT) + "%";
        var pageable = org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(),
                Sort.by(Sort.Direction.ASC, "name"));
        var result = jpa.search(text, search.active(), pageable);
        return new Page<>(result.getContent().stream().map(this::toDomain).toList(),
                pageRequest.page(), pageRequest.size(), result.getTotalElements());
    }

    private Crop toDomain(CropEntity e) {
        return new Crop(e.getId(), e.getCode(), e.getName(), CropUnit.valueOf(e.getUnit()),
                json.read(e.getQualityParameters(), PARAMETERS, List.of()), e.isActive());
    }
}
