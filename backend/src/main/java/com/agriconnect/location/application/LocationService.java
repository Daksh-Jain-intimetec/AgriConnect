package com.agriconnect.location.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.location.domain.District;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.location.domain.LocationRepository;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.location.domain.Places;
import com.agriconnect.location.domain.State;
import com.agriconnect.location.domain.Village;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.domain.Validator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * State, district and village picklists. {@link #resolve} is the one place that checks a submitted address: the
 * district must be in the chosen state and the village in the chosen district, and all must be active.
 */
@Service
public class LocationService {

    private final LocationRepository locations;
    private final AuditRecorder audit;

    public LocationService(LocationRepository locations, AuditRecorder audit) {
        this.locations = locations;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ picklists

    @Transactional(readOnly = true)
    public List<State> states(boolean includeInactive) {
        return locations.states(!includeInactive);
    }

    @Transactional(readOnly = true)
    public List<District> districts(long stateId, boolean includeInactive) {
        return locations.districts(stateId, !includeInactive);
    }

    @Transactional(readOnly = true)
    public List<Village> villages(long districtId, boolean includeInactive) {
        return locations.villages(districtId, !includeInactive);
    }

    /**
     * Checks the picklist ids and returns the place they name. Errors are reported on stateId, districtId and
     * villageId so the form can show them next to the right field.
     */
    @Transactional(readOnly = true)
    public LocationRef resolve(LocationSelection selection, boolean villageRequired) {
        LocationSelection s = selection == null ? new LocationSelection(null, null, null) : selection;
        Validator validator = new Validator()
                .required("stateId", s.stateId(), "State")
                .required("districtId", s.districtId(), "District");
        if (villageRequired) {
            validator.required("villageId", s.villageId(), "Village");
        }
        validator.throwIfInvalid();

        State state = locations.state(s.stateId()).filter(State::active)
                .orElseThrow(() -> ValidationException.single("stateId", "Choose a state from the list."));
        District district = locations.district(s.districtId())
                .filter(District::active)
                .filter(d -> d.stateId() == state.id())
                .orElseThrow(() -> ValidationException.single("districtId",
                        "Choose a district in " + state.name() + "."));
        if (s.villageId() == null) {
            return new LocationRef(state.id(), state.name(), district.id(), district.name(), null, null);
        }
        Village village = locations.village(s.villageId())
                .filter(Village::active)
                .filter(v -> v.districtId() == district.id())
                .orElseThrow(() -> ValidationException.single("villageId",
                        "Choose a village in " + district.name() + "."));
        return new LocationRef(state.id(), state.name(), district.id(), district.name(), village.id(),
                village.name());
    }

    // ------------------------------------------------------------------ admin maintenance

    @Transactional
    public State addState(AuthenticatedUser admin, String name) {
        State candidate = State.create(name);
        if (locations.stateNameTaken(candidate.name(), null)) {
            throw new ConflictException("STATE_EXISTS", candidate.name() + " already exists.");
        }
        State saved = locations.save(candidate);
        audit.record(AuditEntry.of(admin.userId(), "STATE_ADDED", "State", saved.id())
                .withChange(null, Map.of("name", saved.name())));
        return saved;
    }

    @Transactional
    public District addDistrict(AuthenticatedUser admin, long stateId, String name) {
        State state = locations.state(stateId).orElseThrow(() -> new NotFoundException("State", stateId));
        District candidate = District.create(state.id(), name);
        if (locations.districtNameTaken(state.id(), candidate.name(), null)) {
            throw new ConflictException("DISTRICT_EXISTS", candidate.name() + " is already in " + state.name() + ".");
        }
        District saved = locations.save(candidate);
        audit.record(AuditEntry.of(admin.userId(), "DISTRICT_ADDED", "District", saved.id())
                .withChange(null, Map.of("name", saved.name(), "state", state.name())));
        return saved;
    }

    /** Adds many villages at once (one per line or comma-separated). Names already in the district are skipped. */
    @Transactional
    public BulkResult addVillages(AuthenticatedUser admin, long districtId, String names) {
        District district = locations.district(districtId)
                .orElseThrow(() -> new NotFoundException("District", districtId));
        List<String> parsed = Places.splitNames(names);
        if (parsed.isEmpty()) {
            throw ValidationException.single("names", "Enter at least one village name.");
        }
        if (parsed.size() > Places.BULK_MAX) {
            throw ValidationException.single("names", "Add at most " + Places.BULK_MAX + " villages at a time.");
        }
        List<Village> candidates = new ArrayList<>();
        for (String name : parsed) {
            candidates.add(Village.create(district.id(), name)); // validates each name
        }
        List<String> added = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Village candidate : candidates) {
            if (locations.villageNameTaken(district.id(), candidate.name(), null)) {
                skipped.add(candidate.name());
            } else {
                added.add(locations.save(candidate).name());
            }
        }
        audit.record(AuditEntry.of(admin.userId(), "VILLAGES_ADDED", "District", district.id())
                .withChange(null, Map.of("added", added.size(), "skipped", skipped.size())));
        return new BulkResult(added, skipped);
    }

    @Transactional
    public State updateState(AuthenticatedUser admin, long id, String name, Boolean active) {
        State before = locations.state(id).orElseThrow(() -> new NotFoundException("State", id));
        State after = name == null ? before : before.renamed(name);
        if (!after.name().equalsIgnoreCase(before.name()) && locations.stateNameTaken(after.name(), id)) {
            throw new ConflictException("STATE_EXISTS", after.name() + " already exists.");
        }
        after = active == null ? after : after.withActive(active);
        State saved = locations.save(after);
        audit.record(AuditEntry.of(admin.userId(), "STATE_UPDATED", "State", id)
                .withChange(Map.of("name", before.name(), "active", before.active()),
                        Map.of("name", saved.name(), "active", saved.active())));
        return saved;
    }

    @Transactional
    public District updateDistrict(AuthenticatedUser admin, long id, String name, Boolean active) {
        District before = locations.district(id).orElseThrow(() -> new NotFoundException("District", id));
        District after = name == null ? before : before.renamed(name);
        if (!after.name().equalsIgnoreCase(before.name())
                && locations.districtNameTaken(before.stateId(), after.name(), id)) {
            throw new ConflictException("DISTRICT_EXISTS", after.name() + " already exists in this state.");
        }
        after = active == null ? after : after.withActive(active);
        District saved = locations.save(after);
        audit.record(AuditEntry.of(admin.userId(), "DISTRICT_UPDATED", "District", id)
                .withChange(Map.of("name", before.name(), "active", before.active()),
                        Map.of("name", saved.name(), "active", saved.active())));
        return saved;
    }

    @Transactional
    public Village updateVillage(AuthenticatedUser admin, long id, String name, Boolean active) {
        Village before = locations.village(id).orElseThrow(() -> new NotFoundException("Village", id));
        Village after = name == null ? before : before.renamed(name);
        if (!after.name().equalsIgnoreCase(before.name())
                && locations.villageNameTaken(before.districtId(), after.name(), id)) {
            throw new ConflictException("VILLAGE_EXISTS", after.name() + " already exists in this district.");
        }
        after = active == null ? after : after.withActive(active);
        Village saved = locations.save(after);
        audit.record(AuditEntry.of(admin.userId(), "VILLAGE_UPDATED", "Village", id)
                .withChange(Map.of("name", before.name(), "active", before.active()),
                        Map.of("name", saved.name(), "active", saved.active())));
        return saved;
    }

    public record BulkResult(List<String> added, List<String> skipped) {
    }
}
