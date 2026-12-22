package com.agriconnect.centre.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CentrePermissionsTest {

    private static AuthenticatedUser user(Role role) {
        return new AuthenticatedUser(7, "Staff", Set.of(role));
    }

    private static Optional<StaffAssignment> assigned(boolean rates) {
        return Optional.of(new StaffAssignment(1L, 7, 3, true, rates, false));
    }

    @Test
    void adminsCanDoEverythingEverywhere() {
        assertEquals(new CentrePermissions(true, true, true, true, true),
                CentrePermissions.of(user(Role.ADMIN), Optional.empty()));
    }

    @Test
    void managersNeedAnAssignmentAndAGrantForRates() {
        assertEquals(CentrePermissions.NONE, CentrePermissions.of(user(Role.CENTRE_MANAGER), Optional.empty()));
        assertEquals(new CentrePermissions(true, true, false, true, false),
                CentrePermissions.of(user(Role.CENTRE_MANAGER), assigned(false)));
        assertEquals(new CentrePermissions(true, true, true, true, false),
                CentrePermissions.of(user(Role.CENTRE_MANAGER), assigned(true)));
    }

    @Test
    void officersOnlyViewAndEndedAssignmentsGiveNothing() {
        assertEquals(new CentrePermissions(true, false, false, false, false),
                CentrePermissions.of(user(Role.PROCUREMENT_OFFICER), assigned(true)));
        var ended = Optional.of(new StaffAssignment(1L, 7, 3, false, false, false));
        assertEquals(CentrePermissions.NONE, CentrePermissions.of(user(Role.CENTRE_MANAGER), ended));
        assertEquals(CentrePermissions.NONE, CentrePermissions.of(user(Role.FARMER), assigned(false)));
    }
}
