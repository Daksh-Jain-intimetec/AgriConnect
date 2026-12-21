package com.agriconnect.slot.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotPlan;
import com.agriconnect.slot.domain.SlotRepository;
import com.agriconnect.slot.domain.SlotStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Slot and capacity planning by centre managers and admins (FR-4.1, FR-4.2, FR-4.8). */
@Service
public class SlotPlanningService {

    static final int MAX_LIST_DAYS = 62;

    private final CentreAccessPolicy access;
    private final CropRepository crops;
    private final CentreCropRepository centreCrops;
    private final SlotRepository slots;
    private final AuditRecorder audit;
    private final Clock clock;

    public SlotPlanningService(CentreAccessPolicy access, CropRepository crops, CentreCropRepository centreCrops,
                               SlotRepository slots, AuditRecorder audit, Clock clock) {
        this.access = access;
        this.crops = crops;
        this.centreCrops = centreCrops;
        this.slots = slots;
        this.audit = audit;
        this.clock = clock;
    }

    /** All slots at a centre in a date range, for staff. Officers may look; only managers and admins change. */
    @Transactional(readOnly = true)
    public List<Slot> list(AuthenticatedUser user, long centreId, Long cropId, LocalDate from, LocalDate to) {
        access.requireView(user, centreId);
        LocalDate start = from == null ? today() : from;
        LocalDate end = to == null ? start.plusDays(13) : to;
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) >= MAX_LIST_DAYS) {
            throw ValidationException.single("to", "Choose a range of 1 to " + MAX_LIST_DAYS + " days.");
        }
        return slots.findForCentre(centreId, cropId, start, end);
    }

    /** Creates every slot in the plan that does not exist yet. Existing windows are skipped, not changed. */
    @Transactional
    public PlanResult plan(AuthenticatedUser user, long centreId, Long cropId, SlotPlan plan) {
        Centre centre = access.requireManage(user, centreId);
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        Crop crop = crops.findById(cropId).orElseThrow(() -> new NotFoundException("Crop", cropId));
        if (!centre.active()) {
            throw new ConflictException("CENTRE_INACTIVE", "This centre is inactive, so it cannot open slots.");
        }
        boolean accepting = centreCrops.find(centreId, cropId).map(CentreCrop::accepting).orElse(false);
        if (!crop.active() || !accepting) {
            throw new ConflictException("CROP_NOT_ACCEPTED",
                    crop.name() + " is not accepted at this centre. Turn on acceptance first.");
        }
        var occurrences = plan.expand(today());
        LocalDateTime now = LocalDateTime.now(clock);
        int created = 0;
        int skipped = 0;
        for (var occurrence : occurrences) {
            Slot slot = Slot.open(centreId, cropId, occurrence.date(), occurrence.window(), plan.capacityQuantity());
            if (slot.hasStarted(now) || slots.existsWindow(centreId, cropId, slot.date(), slot.startTime())) {
                skipped++;
                continue;
            }
            slots.create(slot, user.userId());
            created++;
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("cropId", cropId);
        after.put("from", plan.from().toString());
        after.put("to", plan.to().toString());
        after.put("weekdays", plan.weekdays().stream().map(Enum::name).sorted().toList());
        after.put("windows", plan.windows().stream().map(w -> w.start() + "-" + w.end()).toList());
        after.put("capacity", plan.capacityQuantity().toString());
        after.put("created", created);
        after.put("skipped", skipped);
        audit.record(AuditEntry.of(user.userId(), "SLOTS_PLANNED", "Centre", centreId).withChange(null, after));
        return new PlanResult(created, skipped);
    }

    @Transactional
    public Slot changeCapacity(AuthenticatedUser user, long centreId, long slotId, BigDecimal capacity) {
        if (capacity == null || capacity.signum() <= 0) {
            throw ValidationException.single("capacity", "Capacity must be greater than zero.");
        }
        if (capacity.scale() > Quantity.SCALE) {
            throw ValidationException.single("capacity", "Use at most two decimal places.");
        }
        Slot before = load(user, centreId, slotId);
        Slot intended = before.withCapacity(Quantity.of(capacity));
        if (!slots.changeCapacity(slotId, intended.capacity())) {
            throw changedMeanwhile();
        }
        return recordChange(user, before, "SLOT_CAPACITY_CHANGED", null);
    }

    @Transactional
    public Slot close(AuthenticatedUser user, long centreId, long slotId, String reason) {
        Slot before = load(user, centreId, slotId);
        before.close();
        return transition(user, before, SlotStatus.OPEN, SlotStatus.CLOSED, "SLOT_CLOSED", reason);
    }

    @Transactional
    public Slot reopen(AuthenticatedUser user, long centreId, long slotId) {
        Slot before = load(user, centreId, slotId);
        before.reopen(LocalDateTime.now(clock));
        return transition(user, before, SlotStatus.CLOSED, SlotStatus.OPEN, "SLOT_REOPENED", null);
    }

    @Transactional
    public Slot remove(AuthenticatedUser user, long centreId, long slotId, String reason) {
        Slot before = load(user, centreId, slotId);
        before.remove();
        return transition(user, before, before.status(), SlotStatus.INACTIVE, "SLOT_REMOVED", reason);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    private Slot transition(AuthenticatedUser user, Slot before, SlotStatus from, SlotStatus to, String action,
                            String reason) {
        if (!slots.changeStatus(before.id(), from, to)) {
            throw changedMeanwhile();
        }
        return recordChange(user, before, action, reason);
    }

    private Slot recordChange(AuthenticatedUser user, Slot before, String action, String reason) {
        Slot after = slots.findById(before.id()).orElseThrow();
        audit.record(AuditEntry.of(user.userId(), action, "Slot", before.id())
                .withChange(snapshot(before), snapshot(after))
                .withReason(reason));
        return after;
    }

    private Slot load(AuthenticatedUser user, long centreId, long slotId) {
        access.requireManage(user, centreId);
        return slots.findById(slotId)
                .filter(slot -> slot.centreId() == centreId)
                .orElseThrow(() -> new NotFoundException("Slot", slotId));
    }

    private static ConflictException changedMeanwhile() {
        return new ConflictException("SLOT_CHANGED", "This slot changed while you were editing it. Reload and try again.");
    }

    private static Map<String, Object> snapshot(Slot slot) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("date", slot.date().toString());
        values.put("window", slot.startTime() + "-" + slot.endTime());
        values.put("capacity", slot.capacity().toString());
        values.put("reserved", slot.reserved().toString());
        values.put("status", slot.status().name());
        return values;
    }

    public record PlanResult(int created, int skipped) {
    }
}
