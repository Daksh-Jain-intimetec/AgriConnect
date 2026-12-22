package com.agriconnect.advisor.application;

import com.agriconnect.advisor.domain.AiGateRepository;
import com.agriconnect.advisor.domain.AiGateStatus;
import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Validator;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The per-centre AI enablement gate (FR-12.8 to FR-12.10). Completed bookings are counted every night and at
 * start-up; every gate change is audited. The gate is enforced here, in the backend, not only in the website.
 */
@Service
public class AiGateService {

    static final int DEFAULT_THRESHOLD = 1000;
    static final int MAX_REASON = 300;
    private static final Logger log = LoggerFactory.getLogger(AiGateService.class);

    private final AiGateRepository gates;
    private final CentreRepository centres;
    private final SettingsReader settings;
    private final AuditRecorder audit;
    private final Notifier notifier;
    private final Clock clock;

    public AiGateService(AiGateRepository gates, CentreRepository centres, SettingsReader settings, AuditRecorder audit,
                         Notifier notifier, Clock clock) {
        this.gates = gates;
        this.centres = centres;
        this.settings = settings;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
    }

    public int threshold() {
        return settings.integer(SettingDefinition.AI_ENABLEMENT_THRESHOLD, DEFAULT_THRESHOLD);
    }

    /** The gate as it stands, judged against today's threshold setting. */
    @Transactional(readOnly = true)
    public AiGateStatus status(long centreId) {
        int threshold = threshold();
        return gates.find(centreId).map(s -> effective(s, threshold))
                .orElseGet(() -> AiGateStatus.notCounted(centreId, threshold));
    }

    @Transactional(readOnly = true)
    public Map<Long, AiGateStatus> statuses(Collection<Long> centreIds) {
        int threshold = threshold();
        Map<Long, AiGateStatus> stored = gates.findAll(centreIds).stream()
                .collect(Collectors.toMap(AiGateStatus::centreId, Function.identity()));
        Map<Long, AiGateStatus> result = new LinkedHashMap<>();
        for (Long id : centreIds) {
            AiGateStatus s = stored.get(id);
            result.put(id, s == null ? AiGateStatus.notCounted(id, threshold) : effective(s, threshold));
        }
        return result;
    }

    /** FR-12.10: advisor and forecast calls for a centre below the threshold get a not-enabled answer. */
    public AiGateStatus requireOpen(long centreId) {
        AiGateStatus status = status(centreId);
        if (!status.isOpen()) {
            throw new ConflictException("AI_NOT_ENABLED", status.adminDisabled()
                    ? "AI features are switched off at this centre by an administrator."
                    : "Coming soon at this centre: " + status.progressLabel() + ".");
        }
        return status;
    }

    @Scheduled(cron = "${agriconnect.ai-gate.recount-cron:0 30 0 * * *}")
    @Transactional
    public void nightlyRecount() {
        recountAll(null);
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void recountAtStartup() {
        try {
            recountAll(null);
        } catch (RuntimeException e) {
            log.warn("AI gate count at start-up failed; it will run again tonight", e);
        }
    }

    /** Counts COMPLETED bookings for every centre. actorId is null for the scheduled job. */
    @Transactional
    public List<AiGateStatus> recountAll(Long actorId) {
        int threshold = threshold();
        var now = clock.instant();
        List<AiGateStatus> results = new ArrayList<>();
        Map<Long, Long> counts = gates.completedBookingsByCentre();
        Map<Long, AiGateStatus> stored = gates.findAll(counts.keySet()).stream()
                .collect(Collectors.toMap(AiGateStatus::centreId, Function.identity()));
        for (var entry : counts.entrySet()) {
            AiGateStatus before = stored.getOrDefault(entry.getKey(), AiGateStatus.notCounted(entry.getKey(), threshold));
            AiGateStatus after = gates.save(before.counted(entry.getValue(), threshold, now));
            if (!before.reached() && after.reached()) {
                opened(after, actorId);
            }
            results.add(after);
        }
        return results;
    }

    @Transactional
    public List<AiGateStatus> recountNow(AuthenticatedUser admin) {
        requireAdmin(admin);
        List<AiGateStatus> results = recountAll(admin.userId());
        audit.record(AuditEntry.of(admin.userId(), "AI_GATE_RECOUNTED", "CentreAiEnablement", "ALL")
                .withChange(null, Map.of("centres", results.size(), "threshold", threshold())));
        return results;
    }

    /** An admin may switch AI features off at a centre, or back on, with a reason (FR-12.8). */
    @Transactional
    public AiGateStatus setAdminDisabled(AuthenticatedUser admin, long centreId, boolean disabled, String reason) {
        requireAdmin(admin);
        String why = reason == null || reason.isBlank() ? null : reason.trim();
        new Validator().required("reason", why, "Reason").maxLength("reason", why, MAX_REASON, "Reason").throwIfInvalid();
        centres.findById(centreId).orElseThrow(() -> new NotFoundException("Centre", centreId));
        AiGateStatus before = status(centreId);
        AiGateStatus after = gates.save(before.withAdminDisabled(disabled));
        audit.record(AuditEntry.of(admin.userId(), disabled ? "AI_GATE_DISABLED" : "AI_GATE_REENABLED",
                        "CentreAiEnablement", centreId)
                .withChange(Map.of("adminDisabled", before.adminDisabled(), "open", before.isOpen()),
                        Map.of("adminDisabled", after.adminDisabled(), "open", after.isOpen()))
                .withReason(why));
        return effective(after, threshold());
    }

    /** Every centre with its gate, for the admin page. */
    @Transactional(readOnly = true)
    public List<CentreGate> all(AuthenticatedUser admin) {
        requireAdmin(admin);
        List<Centre> list = centres.findAll();
        Map<Long, AiGateStatus> byId = statuses(list.stream().map(Centre::id).toList());
        return list.stream().map(c -> new CentreGate(c, byId.get(c.id()))).toList();
    }

    private void opened(AiGateStatus status, Long actorId) {
        audit.record(AuditEntry.of(actorId, "AI_GATE_OPENED", "CentreAiEnablement", status.centreId())
                .withChange(Map.of("reached", false), Map.of("reached", true,
                        "completedBookings", status.completedBookings(), "threshold", status.threshold())));
        notifier.toCentreManagers(status.centreId(), NotificationCategory.ADVISOR, "Readiness advisor now available",
                "Your centre has " + status.completedBookings() + " completed bookings, so the readiness advisor and "
                        + "demand forecast are now switched on.", "/manager/forecast");
    }

    private static AiGateStatus effective(AiGateStatus stored, int threshold) {
        boolean reached = stored.reached() || stored.completedBookings() >= threshold;
        return new AiGateStatus(stored.centreId(), stored.completedBookings(), threshold, reached,
                stored.adminDisabled(), stored.enabledAt(), stored.lastCountedAt());
    }

    private static void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Only an admin can change AI enablement.");
        }
    }

    public record CentreGate(Centre centre, AiGateStatus gate) {
    }
}
