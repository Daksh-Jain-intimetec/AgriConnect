package com.agriconnect.advisor.application;

import com.agriconnect.advisor.domain.RuleSet;
import com.agriconnect.advisor.domain.RuleSetRepository;
import com.agriconnect.advisor.domain.RuleSetTerms;
import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Validator;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The advisor rule-set editor (section 5, Admin). A change is always a new version; activating an earlier version
 * is the rollback (section 10.2). Every change is audited.
 */
@Service
public class RuleSetService {

    static final int MAX_REASON = 300;

    private final RuleSetRepository ruleSets;
    private final CropRepository crops;
    private final AuditRecorder audit;
    private final Clock clock;

    public RuleSetService(RuleSetRepository ruleSets, CropRepository crops, AuditRecorder audit, Clock clock) {
        this.ruleSets = ruleSets;
        this.crops = crops;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RuleSet> versions(AuthenticatedUser admin, long cropId) {
        requireAdmin(admin);
        crop(cropId);
        return ruleSets.findByCrop(cropId);
    }

    /** The active rule set's storage list, which farmers choose from on the readiness form. */
    @Transactional(readOnly = true)
    public Optional<RuleSet> active(long cropId) {
        return ruleSets.findActive(cropId);
    }

    @Transactional
    public RuleSet create(AuthenticatedUser admin, long cropId, RuleSetTerms terms, boolean activate) {
        requireAdmin(admin);
        crop(cropId);
        RuleSet saved = ruleSets.create(RuleSet.draft(cropId, ruleSets.maxVersion(cropId) + 1, terms, admin.userId(),
                clock.instant()));
        audit.record(AuditEntry.of(admin.userId(), "RULE_SET_CREATED", "ReadinessRuleSet", saved.id())
                .withChange(null, describe(saved)));
        if (activate) {
            return activate(admin, saved.id(), "Activated when created");
        }
        return saved;
    }

    /** Activates a version; activating an older one is a rollback. */
    @Transactional
    public RuleSet activate(AuthenticatedUser admin, long ruleSetId, String reason) {
        requireAdmin(admin);
        String why = reason(reason);
        RuleSet target = ruleSets.findById(ruleSetId).orElseThrow(() -> new NotFoundException("Rule set", ruleSetId));
        Optional<RuleSet> previous = ruleSets.findActive(target.cropId());
        ruleSets.activate(target, clock.instant());
        audit.record(AuditEntry.of(admin.userId(), "RULE_SET_ACTIVATED", "ReadinessRuleSet", target.id())
                .withChange(Map.of("activeVersion", previous.map(RuleSet::version).map(Object.class::cast).orElse("none")),
                        Map.of("activeVersion", target.version(), "cropId", target.cropId()))
                .withReason(why));
        return ruleSets.findById(ruleSetId).orElseThrow();
    }

    /** Leaves the crop with no active rules, so the advisor is off for it; booking is unaffected (FR-13.13). */
    @Transactional
    public void deactivate(AuthenticatedUser admin, long ruleSetId, String reason) {
        requireAdmin(admin);
        String why = reason(reason);
        RuleSet target = ruleSets.findById(ruleSetId).orElseThrow(() -> new NotFoundException("Rule set", ruleSetId));
        if (!target.active()) {
            return;
        }
        ruleSets.deactivate(target);
        audit.record(AuditEntry.of(admin.userId(), "RULE_SET_DEACTIVATED", "ReadinessRuleSet", target.id())
                .withChange(Map.of("activeVersion", target.version()), Map.of("activeVersion", "none"))
                .withReason(why));
    }

    private Crop crop(long cropId) {
        return crops.findById(cropId).orElseThrow(() -> new NotFoundException("Crop", cropId));
    }

    private static String reason(String reason) {
        String why = reason == null || reason.isBlank() ? null : reason.trim();
        new Validator().required("reason", why, "Reason").maxLength("reason", why, MAX_REASON, "Reason")
                .throwIfInvalid();
        return why;
    }

    private static Map<String, Object> describe(RuleSet r) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("cropId", r.cropId());
        values.put("version", r.version());
        values.put("moisture", r.moistureMin() + "-" + r.moistureMax() + " (zero at " + r.moistureZeroLimit() + ")");
        values.put("days", r.freshDays() + "/" + r.staleDays() + " (max " + r.maxDaysSinceHarvest() + ")");
        values.put("weights", r.weights().moisture() + "/" + r.weights().freshness() + "/" + r.weights().storage()
                + "/" + r.weights().evidence());
        values.put("storage", r.storageMapping().toString());
        values.put("minEvidenceSamples", r.minEvidenceSamples());
        values.put("bands", r.unlikelyThreshold() + "/" + r.likelyThreshold());
        values.put("waits", r.waitMediumMinutes() + "/" + r.waitHighMinutes() + " min, penalties "
                + r.penaltyMedium() + "/" + r.penaltyHigh());
        return values;
    }

    private static void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Only an admin can manage advisor rule sets.");
        }
    }
}
