package com.agriconnect.crop.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.crop.domain.CropSearch;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.crop.domain.QualityParameter;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin maintenance of the crop catalogue (FR-3.1, FR-3.6). Callers must already be checked as ADMIN. */
@Service
public class CropMasterService {

    private final CropRepository crops;
    private final AuditRecorder audit;

    public CropMasterService(CropRepository crops, AuditRecorder audit) {
        this.crops = crops;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<Crop> search(CropSearch search, PageRequest pageRequest) {
        return crops.search(search, pageRequest);
    }

    @Transactional(readOnly = true)
    public Crop get(long cropId) {
        return load(cropId);
    }

    @Transactional
    public Crop create(AuthenticatedUser admin, String code, String name, CropUnit unit,
                       List<QualityParameter> parameters) {
        Crop candidate = Crop.create(code, name, unit, parameters);
        if (crops.existsByCode(candidate.code())) {
            throw new ConflictException("CROP_CODE_TAKEN", "A crop with code " + candidate.code() + " already exists.");
        }
        Crop saved = crops.save(candidate);
        audit.record(AuditEntry.of(admin.userId(), "CROP_CREATED", "Crop", saved.id())
                .withChange(null, snapshot(saved)));
        return saved;
    }

    @Transactional
    public Crop update(AuthenticatedUser admin, long cropId, String name, List<QualityParameter> parameters) {
        Crop before = load(cropId);
        Crop saved = crops.save(before.withDetails(name, parameters));
        audit.record(AuditEntry.of(admin.userId(), "CROP_UPDATED", "Crop", cropId)
                .withChange(snapshot(before), snapshot(saved)));
        return saved;
    }

    @Transactional
    public Crop changeStatus(AuthenticatedUser admin, long cropId, boolean active, String reason) {
        Crop before = load(cropId);
        Crop saved = crops.save(active ? before.activate() : before.deactivate());
        audit.record(AuditEntry.of(admin.userId(), active ? "CROP_ACTIVATED" : "CROP_DEACTIVATED", "Crop", cropId)
                .withChange(Map.of("active", before.active()), Map.of("active", saved.active()))
                .withReason(reason));
        return saved;
    }

    private Crop load(long cropId) {
        return crops.findById(cropId).orElseThrow(() -> new NotFoundException("Crop", cropId));
    }

    private static Map<String, Object> snapshot(Crop crop) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("code", crop.code());
        values.put("name", crop.name());
        values.put("unit", crop.unit().name());
        values.put("qualityParameters", crop.qualityParameters().stream().map(QualityParameter::name).toList());
        return values;
    }
}
