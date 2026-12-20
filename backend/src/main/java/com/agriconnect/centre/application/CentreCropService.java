package com.agriconnect.centre.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import com.agriconnect.centre.domain.Deduction;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateConfigRepository;
import com.agriconnect.centre.domain.RateSchedule;
import com.agriconnect.centre.domain.RateTerms;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Crop acceptance (FR-3.3) and date-effective rates (FR-3.4, FR-3.5) for one centre. */
@Service
public class CentreCropService {

    private final CentreAccessPolicy access;
    private final CropRepository crops;
    private final CentreCropRepository centreCrops;
    private final RateConfigRepository rates;
    private final AuditRecorder audit;
    private final Clock clock;

    public CentreCropService(CentreAccessPolicy access, CropRepository crops, CentreCropRepository centreCrops,
                             RateConfigRepository rates, AuditRecorder audit, Clock clock) {
        this.access = access;
        this.crops = crops;
        this.centreCrops = centreCrops;
        this.rates = rates;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * One row per active crop, plus inactive crops the centre still has acceptance or rate history for,
     * with today's rate and the next scheduled one.
     */
    @Transactional(readOnly = true)
    public List<CropAtCentre> overview(AuthenticatedUser user, long centreId) {
        access.requireView(user, centreId);
        LocalDate today = today();
        Map<Long, CentreCrop> acceptance = centreCrops.findByCentre(centreId).stream()
                .collect(Collectors.toMap(CentreCrop::cropId, Function.identity()));
        Map<Long, List<RateConfig>> ratesByCrop = rates.findByCentre(centreId).stream()
                .collect(Collectors.groupingBy(RateConfig::cropId));
        return crops.findAll().stream()
                .filter(crop -> crop.active() || acceptance.containsKey(crop.id()) || ratesByCrop.containsKey(crop.id()))
                .map(crop -> {
                    var schedule = new RateSchedule(ratesByCrop.getOrDefault(crop.id(), List.of()));
                    boolean accepting = Optional.ofNullable(acceptance.get(crop.id()))
                            .map(CentreCrop::accepting).orElse(false);
                    return new CropAtCentre(crop, accepting, schedule.rateOn(today), schedule.nextScheduled(today));
                })
                .toList();
    }

    @Transactional
    public CropAtCentre setAccepting(AuthenticatedUser user, long centreId, long cropId, boolean accepting) {
        Centre centre = access.requireManage(user, centreId);
        Crop crop = loadCrop(cropId);
        if (accepting && !centre.active()) {
            throw new ConflictException("CENTRE_INACTIVE", "This centre is inactive, so it cannot accept crops.");
        }
        if (accepting && !crop.active()) {
            throw new ConflictException("CROP_INACTIVE", crop.name() + " is inactive in the crop master.");
        }
        CentreCrop before = centreCrops.lock(centreId, cropId);
        CentreCrop saved = before.accepting() == accepting
                ? before : centreCrops.save(before.withAccepting(accepting), user.userId());
        if (before.accepting() != accepting) {
            audit.record(AuditEntry.of(user.userId(), accepting ? "CROP_ACCEPTANCE_ON" : "CROP_ACCEPTANCE_OFF",
                            "CentreCrop", saved.id())
                    .withChange(Map.of("accepting", before.accepting()),
                            Map.of("centreId", centreId, "cropId", cropId, "accepting", accepting)));
        }
        var schedule = new RateSchedule(rates.findByCentreAndCrop(centreId, cropId));
        LocalDate today = today();
        return new CropAtCentre(crop, saved.accepting(), schedule.rateOn(today), schedule.nextScheduled(today));
    }

    @Transactional(readOnly = true)
    public List<RateConfig> rateHistory(AuthenticatedUser user, long centreId, long cropId) {
        access.requireView(user, centreId);
        loadCrop(cropId);
        return new RateSchedule(rates.findByCentreAndCrop(centreId, cropId)).newestFirst();
    }

    @Transactional
    public RateConfig addRate(AuthenticatedUser user, long centreId, long cropId, RateTerms terms) {
        Centre centre = access.requireRateManagement(user, centreId);
        Crop crop = loadCrop(cropId);
        if (!centre.active() || !crop.active()) {
            throw new ConflictException("INACTIVE_MASTER", "Rates can only be added for active centres and crops.");
        }
        RateConfig candidate = RateConfig.propose(centreId, cropId, terms, today());
        centreCrops.lock(centreId, cropId);
        new RateSchedule(rates.findByCentreAndCrop(centreId, cropId)).requireNoConflict(candidate);
        RateConfig saved = rates.save(candidate, user.userId());
        audit.record(AuditEntry.of(user.userId(), "RATE_CREATED", "RateConfig", saved.id())
                .withChange(null, snapshot(saved)));
        return saved;
    }

    @Transactional
    public RateConfig reviseRate(AuthenticatedUser user, long centreId, long rateId, RateTerms terms) {
        access.requireRateManagement(user, centreId);
        RateConfig before = loadRate(centreId, rateId);
        centreCrops.lock(centreId, before.cropId());
        RateConfig revised = before.revise(terms, today());
        new RateSchedule(rates.findByCentreAndCrop(centreId, before.cropId())).requireNoConflict(revised);
        RateConfig saved = rates.save(revised, user.userId());
        audit.record(AuditEntry.of(user.userId(), "RATE_UPDATED", "RateConfig", rateId)
                .withChange(snapshot(before), snapshot(saved)));
        return saved;
    }

    @Transactional
    public RateConfig cancelRate(AuthenticatedUser user, long centreId, long rateId, String reason) {
        access.requireRateManagement(user, centreId);
        RateConfig before = loadRate(centreId, rateId);
        RateConfig saved = rates.save(before.cancel(today()), user.userId());
        audit.record(AuditEntry.of(user.userId(), "RATE_CANCELLED", "RateConfig", rateId)
                .withChange(snapshot(before), Map.of("active", false))
                .withReason(reason));
        return saved;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    private Crop loadCrop(long cropId) {
        return crops.findById(cropId).orElseThrow(() -> new NotFoundException("Crop", cropId));
    }

    private RateConfig loadRate(long centreId, long rateId) {
        return rates.findById(rateId)
                .filter(rate -> rate.centreId() == centreId)
                .orElseThrow(() -> new NotFoundException("Rate", rateId));
    }

    private static Map<String, Object> snapshot(RateConfig rate) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("centreId", rate.centreId());
        values.put("cropId", rate.cropId());
        values.put("ratePerUnit", rate.ratePerUnit().toPlainString());
        values.put("effectiveFrom", rate.effectiveFrom().toString());
        values.put("effectiveTo", rate.effectiveTo() == null ? "open" : rate.effectiveTo().toString());
        values.put("priority", rate.priority());
        values.put("deductions", rate.deductions().stream().map(Deduction::code).toList());
        return values;
    }

    public record CropAtCentre(Crop crop, boolean accepting, Optional<RateConfig> currentRate,
                               Optional<RateConfig> nextRate) {
    }
}
