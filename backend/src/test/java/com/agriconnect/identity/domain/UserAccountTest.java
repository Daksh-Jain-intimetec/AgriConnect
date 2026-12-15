package com.agriconnect.identity.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UserAccountTest {

    private final UserAccount officer = UserAccount.register("Asha Rao", " Asha@Example.COM ", "9876543210",
            "hash", Set.of(Role.PROCUREMENT_OFFICER), Instant.EPOCH);

    @Test
    void emailIsStoredTrimmedAndLowerCase() {
        assertEquals("asha@example.com", officer.email());
    }

    @Test
    void deactivatingTwiceIsRejected() {
        UserAccount inactive = officer.deactivate();

        assertFalse(inactive.isActive());
        assertThrows(ConflictException.class, inactive::deactivate);
    }

    @Test
    void theFarmerRoleCannotBeCombinedWithStaffRoles() {
        assertThrows(ValidationException.class,
                () -> officer.assignRoles(Set.of(Role.FARMER, Role.PROCUREMENT_OFFICER)));
    }

    @Test
    void staffCanHoldMoreThanOneStaffRole() {
        UserAccount both = officer.assignRoles(Set.of(Role.PROCUREMENT_OFFICER, Role.CENTRE_MANAGER));

        assertEquals(Set.of(Role.PROCUREMENT_OFFICER, Role.CENTRE_MANAGER), both.roles());
    }

    @Test
    void anEmptyRoleSetIsRejected() {
        assertThrows(ValidationException.class, () -> officer.assignRoles(Set.of()));
    }
}
