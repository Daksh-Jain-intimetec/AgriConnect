package com.agriconnect.centre.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.RateTerms;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.support.TestPlaces;
import com.agriconnect.support.FixedClock;
import com.agriconnect.support.InMemoryCentreCropRepository;
import com.agriconnect.support.InMemoryCentreRepository;
import com.agriconnect.support.InMemoryCropRepository;
import com.agriconnect.support.InMemoryRateConfigRepository;
import com.agriconnect.support.InMemoryStaffAssignmentRepository;
import com.agriconnect.support.RecordingAuditRecorder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CentreCropServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1, "Admin", Set.of(Role.ADMIN));
    private static final AuthenticatedUser MANAGER = new AuthenticatedUser(2, "Manager", Set.of(Role.CENTRE_MANAGER));
    private static final AuthenticatedUser OFFICER = new AuthenticatedUser(3, "Officer",
            Set.of(Role.PROCUREMENT_OFFICER));

    private final InMemoryCentreRepository centres = new InMemoryCentreRepository();
    private final InMemoryCropRepository crops = new InMemoryCropRepository();
    private final InMemoryCentreCropRepository centreCrops = new InMemoryCentreCropRepository();
    private final InMemoryRateConfigRepository rates = new InMemoryRateConfigRepository();
    private final InMemoryStaffAssignmentRepository assignments = new InMemoryStaffAssignmentRepository();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final CentreCropService service = new CentreCropService(new CentreAccessPolicy(centres, assignments),
            crops, centreCrops, rates, audit, FixedClock.at9amIst());

    private long centreId;
    private long otherCentreId;
    private long wheatId;

    @BeforeEach
    void setUp() {
        centreId = centres.save(Centre.create("INPC00001", "Kurnool", TestPlaces.KURNOOL, "Market yard")).id();
        otherCentreId = centres.save(Centre.create("INPC00002", "Anantapur", TestPlaces.ANANTAPUR, "Yard")).id();
        wheatId = crops.save(Crop.create("WHEAT", "Wheat", CropUnit.QUINTAL, List.of())).id();
        assignments.save(StaffAssignment.assign(MANAGER.userId(), centreId, false), ADMIN.userId());
        assignments.save(StaffAssignment.assign(OFFICER.userId(), centreId, false), ADMIN.userId());
    }

    private static RateTerms terms(String amount, String from, String to, int priority) {
        return new RateTerms(new BigDecimal(amount), List.of(), LocalDate.parse(from),
                to == null ? null : LocalDate.parse(to), priority);
    }

    @Test
    void managerTogglesAcceptanceAtTheirOwnCentreOnly() {
        var result = service.setAccepting(MANAGER, centreId, wheatId, true);

        assertTrue(result.accepting());
        assertEquals(List.of("CROP_ACCEPTANCE_ON"), audit.actions());
        assertThrows(ForbiddenException.class, () -> service.setAccepting(MANAGER, otherCentreId, wheatId, true));
        assertThrows(ForbiddenException.class, () -> service.setAccepting(OFFICER, centreId, wheatId, true));
    }

    @Test
    void ratesNeedTheSeparateGrantForManagers() {
        assertThrows(ForbiddenException.class,
                () -> service.addRate(MANAGER, centreId, wheatId, terms("2275", "2026-12-10", null, 0)));

        var assignment = assignments.find(MANAGER.userId(), centreId).orElseThrow();
        assignments.save(assignment.withRatePermission(true), ADMIN.userId());
        var saved = service.addRate(MANAGER, centreId, wheatId, terms("2275", "2026-12-10", null, 0));

        assertEquals(new BigDecimal("2275"), saved.ratePerUnit());
        assertEquals(1, centreCrops.locks());
        assertEquals(List.of("RATE_CREATED"), audit.actions());
    }

    @Test
    void overlappingRateIsRejectedAndNothingIsSaved() {
        service.addRate(ADMIN, centreId, wheatId, terms("2275", "2026-12-10", null, 0));

        var ex = assertThrows(ConflictException.class,
                () -> service.addRate(ADMIN, centreId, wheatId, terms("2300", "2027-01-01", null, 0)));

        assertEquals("RATE_OVERLAP", ex.code());
        assertEquals(1, rates.findByCentreAndCrop(centreId, wheatId).size());
    }

    @Test
    void overviewShowsTodaysRateAndTheNextOne() {
        rates.seed(new com.agriconnect.centre.domain.RateConfig(null, centreId, wheatId, new BigDecimal("2200"),
                List.of(), LocalDate.parse("2026-11-01"), LocalDate.parse("2026-12-31"), 0, true));
        service.addRate(ADMIN, centreId, wheatId, terms("2300", "2027-01-01", null, 0));

        var row = service.overview(OFFICER, centreId).get(0);

        assertFalse(row.accepting());
        assertEquals(new BigDecimal("2200"), row.currentRate().orElseThrow().ratePerUnit());
        assertEquals(new BigDecimal("2300"), row.nextRate().orElseThrow().ratePerUnit());
    }

    @Test
    void aRateFromAnotherCentreCannotBeEditedThroughThisOne() {
        var other = service.addRate(ADMIN, otherCentreId, wheatId, terms("2275", "2026-12-10", null, 0));

        assertThrows(com.agriconnect.shared.domain.NotFoundException.class,
                () -> service.cancelRate(ADMIN, centreId, other.id(), "wrong centre"));
    }
}
