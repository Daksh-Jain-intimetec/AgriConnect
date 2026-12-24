package com.agriconnect.centre.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.centre.domain.Centre;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.TestPlaces;
import com.agriconnect.support.InMemoryCentreRepository;
import com.agriconnect.support.InMemoryStaffAssignmentRepository;
import com.agriconnect.support.InMemoryUserRepository;
import com.agriconnect.support.RecordingAuditRecorder;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CentreStaffServiceTest {

    private final InMemoryCentreRepository centres = new InMemoryCentreRepository();
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryStaffAssignmentRepository assignments = new InMemoryStaffAssignmentRepository();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final CentreStaffService service = new CentreStaffService(new CentreAccessPolicy(centres, assignments),
            assignments, users, audit);

    private AuthenticatedUser admin;
    private AuthenticatedUser manager;
    private UserAccount officer;
    private UserAccount otherManager;
    private long centreId;

    private UserAccount user(String name, String mobile, Role role) {
        return users.save(UserAccount.register(name, name.toLowerCase() + "@example.com", mobile, "hash",
                Set.of(role), Instant.EPOCH));
    }

    private static AuthenticatedUser asCaller(UserAccount account) {
        return new AuthenticatedUser(account.id(), account.fullName(), account.roles());
    }

    @BeforeEach
    void setUp() {
        admin = asCaller(user("Admin", "9000000001", Role.ADMIN));
        UserAccount managerAccount = user("Meena", "9000000002", Role.CENTRE_MANAGER);
        manager = asCaller(managerAccount);
        officer = user("Arjun", "9000000003", Role.PROCUREMENT_OFFICER);
        otherManager = user("Kiran", "9000000004", Role.CENTRE_MANAGER);
        user("Ravi", "9000000005", Role.FARMER);
        centreId = centres.save(Centre.create("INPC00001", "Kurnool", TestPlaces.KURNOOL, "Market yard")).id();
        assignments.save(StaffAssignment.assign(managerAccount.id(), centreId, false), admin.userId());
    }

    @Test
    void managerAssignsAndRemovesOfficersAtTheirCentre() {
        var member = service.assign(manager, centreId, officer.id(), false);
        assertEquals("Arjun", member.user().fullName());
        assertEquals(2, service.staff(manager, centreId).size());

        service.remove(manager, centreId, officer.id(), "Moved");
        assertEquals(1, service.staff(manager, centreId).size());
        assertEquals(java.util.List.of("STAFF_ASSIGNED", "STAFF_REMOVED"), audit.actions());

        var again = service.assign(manager, centreId, officer.id(), false);
        assertTrue(again.assignment().active());
    }

    @Test
    void managerCannotAssignManagersOrGrantRates() {
        assertThrows(ForbiddenException.class, () -> service.assign(manager, centreId, otherManager.id(), false));
        assertThrows(ForbiddenException.class, () -> service.assign(manager, centreId, officer.id(), true));
        assertThrows(ForbiddenException.class,
                () -> service.setRatePermission(manager, centreId, manager.userId(), true));
    }

    @Test
    void ratePermissionIsForManagersAndOnlyAdminsGrantIt() {
        assertThrows(ValidationException.class, () -> service.assign(admin, centreId, officer.id(), true));

        var granted = service.setRatePermission(admin, centreId, manager.userId(), true);
        assertTrue(granted.assignment().canManageRates());

        var removed = service.setRatePermission(admin, centreId, manager.userId(), false);
        assertFalse(removed.assignment().canManageRates());
    }

    @Test
    void duplicatesAndFarmersAreRejected() {
        service.assign(admin, centreId, officer.id(), false);
        assertThrows(ConflictException.class, () -> service.assign(admin, centreId, officer.id(), false));
        assertThrows(ValidationException.class, () -> service.assign(admin, centreId, 5L, false));
    }

    @Test
    void candidatesExcludeStaffAlreadyHere() {
        assertEquals(1, service.candidates(manager, centreId, null, null).size());
        service.assign(manager, centreId, officer.id(), false);
        assertTrue(service.candidates(manager, centreId, null, null).isEmpty());
        assertThrows(ForbiddenException.class,
                () -> service.candidates(manager, centreId, Role.CENTRE_MANAGER, null));
    }

    @Test
    void managerCannotRemoveThemselvesOrAnotherManager() {
        assertThrows(ConflictException.class, () -> service.remove(manager, centreId, manager.userId(), null));
        service.assign(admin, centreId, otherManager.id(), false);
        assertThrows(ForbiddenException.class, () -> service.remove(manager, centreId, otherManager.id(), null));
    }
}
