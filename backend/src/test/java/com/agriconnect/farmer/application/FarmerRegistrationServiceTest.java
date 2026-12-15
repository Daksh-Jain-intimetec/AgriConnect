package com.agriconnect.farmer.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.farmer.domain.FarmerRegistration;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.shared.domain.FieldError;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.FakePasswordHasher;
import com.agriconnect.support.FixedClock;
import com.agriconnect.support.InMemoryFarmerProfileRepository;
import com.agriconnect.support.InMemoryUserRepository;
import com.agriconnect.support.RecordingAuditRecorder;
import java.util.List;
import org.junit.jupiter.api.Test;

class FarmerRegistrationServiceTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryFarmerProfileRepository profiles = new InMemoryFarmerProfileRepository();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final FarmerRegistrationService service = new FarmerRegistrationService(users, profiles,
            new FakePasswordHasher(), audit, FixedClock.at9amIst());

    private FarmerRegistration valid() {
        return new FarmerRegistration("Ravi Kumar", "9876543210", "ravi@example.com", "Rampur", "Nashik",
                "Maharashtra", "harvest2026");
    }

    @Test
    void registrationCreatesAFarmerAccountAndAPendingProfile() {
        var user = service.register(valid());

        assertEquals(java.util.Set.of(Role.FARMER), user.roles());
        var profile = profiles.findByUserId(user.id()).orElseThrow();
        assertEquals(VerificationStatus.PENDING, profile.verificationStatus());
        assertEquals("Nashik", profile.district());
        assertEquals(List.of("FARMER_REGISTERED"), audit.actions());
    }

    @Test
    void thePasswordIsStoredOnlyAsAHash() {
        var user = service.register(valid());

        assertFalse(user.passwordHash().equals("harvest2026"));
        assertTrue(user.passwordHash().startsWith("hashed:"));
    }

    @Test
    void duplicateEmailAndMobileAreBothReportedAgainstTheirFields() {
        service.register(valid());

        var ex = assertThrows(ValidationException.class, () -> service.register(valid()));

        assertEquals(List.of("email", "mobile"), ex.fieldErrors().stream().map(FieldError::field).toList());
        assertEquals(1, users.count());
        assertEquals(1, profiles.count());
    }

    @Test
    void aPasswordWithoutADigitIsRejected() {
        var weak = new FarmerRegistration("Ravi", "9876543210", "ravi@example.com", null, "Nashik", null,
                "onlyletters");

        var ex = assertThrows(ValidationException.class, () -> service.register(weak));

        assertEquals("password", ex.fieldErrors().getFirst().field());
    }

    @Test
    void districtIsMandatory() {
        var noDistrict = new FarmerRegistration("Ravi", "9876543210", "ravi@example.com", null, " ", null,
                "harvest2026");

        var ex = assertThrows(ValidationException.class, () -> service.register(noDistrict));

        assertEquals("district", ex.fieldErrors().getFirst().field());
    }
}
