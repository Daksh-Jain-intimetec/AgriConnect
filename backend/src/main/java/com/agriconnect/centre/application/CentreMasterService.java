package com.agriconnect.centre.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentrePermissions;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.centre.domain.CentreSearch;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.StaffAssignmentRepository;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.shared.domain.CodeSequence;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Centre master maintenance (FR-3.2, FR-3.6). Create, update and status changes are admin-only. */
@Service
public class CentreMasterService {

    private final CentreRepository centres;
    private final StaffAssignmentRepository assignments;
    private final LocationService locations;
    private final CodeSequence codes;
    private final AuditRecorder audit;

    public CentreMasterService(CentreRepository centres, StaffAssignmentRepository assignments,
                               LocationService locations, CodeSequence codes, AuditRecorder audit) {
        this.centres = centres;
        this.assignments = assignments;
        this.locations = locations;
        this.codes = codes;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<Centre> search(CentreSearch search, PageRequest pageRequest) {
        return centres.search(search, pageRequest);
    }

    @Transactional(readOnly = true)
    public Centre get(long centreId) {
        return load(centreId);
    }

    /** The code is issued here (INPC00001, INPC00002, ...); admins no longer type it. */
    @Transactional
    public Centre create(AuthenticatedUser admin, String name, LocationSelection place, String address) {
        LocationRef location = locations.resolve(place, false);
        Centre.create("INPC00000", name, location, address); // validate before a code is used up
        Centre candidate = Centre.create(Centre.codeFor(codes.next(CodeSequence.CENTRE)), name, location, address);
        if (centres.existsByCode(candidate.code())) {
            throw new ConflictException("CENTRE_CODE_TAKEN",
                    "A centre with code " + candidate.code() + " already exists.");
        }
        Centre saved = centres.save(candidate);
        audit.record(AuditEntry.of(admin.userId(), "CENTRE_CREATED", "Centre", saved.id())
                .withChange(null, snapshot(saved)));
        return saved;
    }

    @Transactional
    public Centre update(AuthenticatedUser admin, long centreId, String name, LocationSelection place,
                         String address) {
        Centre before = load(centreId);
        LocationRef location = locations.resolve(place, false);
        Centre saved = centres.save(before.withDetails(name, location, address));
        audit.record(AuditEntry.of(admin.userId(), "CENTRE_UPDATED", "Centre", centreId)
                .withChange(snapshot(before), snapshot(saved)));
        return saved;
    }

    @Transactional
    public Centre changeStatus(AuthenticatedUser admin, long centreId, boolean active, String reason) {
        Centre before = load(centreId);
        Centre saved = centres.save(active ? before.activate() : before.deactivate());
        audit.record(AuditEntry.of(admin.userId(), active ? "CENTRE_ACTIVATED" : "CENTRE_DEACTIVATED", "Centre",
                        centreId)
                .withChange(Map.of("active", before.active()), Map.of("active", saved.active()))
                .withReason(reason));
        return saved;
    }

    /**
     * Centres the user works on, with what they may do at each. Admins see every active centre;
     * officers and managers see their active assignments, including inactive centres they still hold.
     */
    @Transactional(readOnly = true)
    public List<CentreWithPermissions> myCentres(AuthenticatedUser user) {
        if (user.isAdmin()) {
            return centres.findAllActive().stream()
                    .map(c -> new CentreWithPermissions(c, CentrePermissions.of(user, Optional.empty())))
                    .toList();
        }
        Map<Long, StaffAssignment> byCentre = assignments.activeFor(user.userId()).stream()
                .collect(Collectors.toMap(StaffAssignment::centreId, Function.identity()));
        return centres.findByIds(byCentre.keySet()).stream()
                .map(c -> new CentreWithPermissions(c, CentrePermissions.of(user, Optional.of(byCentre.get(c.id())))))
                .filter(c -> c.permissions().canView())
                .toList();
    }

    private Centre load(long centreId) {
        return centres.findById(centreId).orElseThrow(() -> new NotFoundException("Centre", centreId));
    }

    private static Map<String, Object> snapshot(Centre centre) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("code", centre.code());
        values.put("name", centre.name());
        values.put("place", centre.location().label());
        values.put("address", centre.address());
        return values;
    }

    public record CentreWithPermissions(Centre centre, CentrePermissions permissions) {
    }
}
