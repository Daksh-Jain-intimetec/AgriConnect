package com.agriconnect.farmer.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.farmer.domain.FarmerRegistration;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.domain.District;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.location.domain.State;
import com.agriconnect.location.domain.Village;
import com.agriconnect.shared.domain.FieldError;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.FakePasswordHasher;
import com.agriconnect.support.FixedClock;
import com.agriconnect.support.InMemoryCodeSequence;
import com.agriconnect.support.InMemoryFarmerProfileRepository;
import com.agriconnect.support.InMemoryLocationRepository;
import com.agriconnect.support.InMemoryUserRepository;
import com.agriconnect.support.RecordingAuditRecorder;
import java.util.List;
import org.junit.jupiter.api.Test;

class FarmerRegistrationServiceTest {

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryFarmerProfileRepository profiles = new InMemoryFarmerProfileRepository();
    private final InMemoryLocationRepository places = new InMemoryLocationRepository();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final FarmerRegistrationService service = new FarmerRegistrationService(users, profiles,
            new FakePasswordHasher(), new LocationService(places, audit), new InMemoryCodeSequence(), audit,
            FixedClock.at9amIst());

    private final State maharashtra = places.save(State.create("Maharashtra"));
    private final District nashik = places.save(District.create(maharashtra.id(), "Nashik"));
    private final Village rampur = places.save(Village.create(nashik.id(), "Rampur"));
    private final State rajasthan = places.save(State.create("Rajasthan"));
    private final District bundi = places.save(District.create(rajasthan.id(), "Bundi"));

    private FarmerRegistration valid(String mobile, String email) {
        return new FarmerRegistration("Ravi Kumar", mobile, email,
                new LocationSelection(maharashtra.id(), nashik.id(), rampur.id()), "harvest2026");
    }

    private FarmerRegistration valid() {
        return valid("9876543210", "ravi@example.com");
    }

    @Test
    void registrationCreatesAFarmerWithTheNextCodeAndAnUnverifiedMobile() {
        var first = service.register(valid());
        var second = service.register(valid("9876543211", "sita@example.com"));

        assertEquals(java.util.Set.of(Role.FARMER), first.user().roles());
        assertEquals("KIS-00001", first.profile().farmerCode());
        assertEquals("KIS-00002", second.profile().farmerCode());
        var profile = profiles.findByUserId(first.user().id()).orElseThrow();
        assertEquals(VerificationStatus.PENDING, profile.verificationStatus());
        assertEquals("Nashik", profile.district());
        assertEquals("Rampur", profile.village());
        assertEquals("Maharashtra", profile.state());
        assertEquals("FARMER_REGISTERED", audit.actions().getLast());
    }

    @Test
    void thePasswordIsStoredOnlyAsAHash() {
        var user = service.register(valid()).user();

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
        var weak = new FarmerRegistration("Ravi", "9876543210", "ravi@example.com",
                new LocationSelection(maharashtra.id(), nashik.id(), rampur.id()), "onlyletters");

        var ex = assertThrows(ValidationException.class, () -> service.register(weak));

        assertEquals("password", ex.fieldErrors().getFirst().field());
    }

    @Test
    void stateDistrictAndVillageAreAllRequired() {
        var none = new FarmerRegistration("Ravi", "9876543210", "ravi@example.com",
                new LocationSelection(null, null, null), "harvest2026");

        var ex = assertThrows(ValidationException.class, () -> service.register(none));

        assertEquals(List.of("stateId", "districtId", "villageId"),
                ex.fieldErrors().stream().map(FieldError::field).toList());
    }

    @Test
    void theDistrictMustBelongToTheStateAndTheVillageToTheDistrict() {
        var wrongDistrict = new FarmerRegistration("Ravi", "9876543210", "ravi@example.com",
                new LocationSelection(maharashtra.id(), bundi.id(), rampur.id()), "harvest2026");
        var wrongVillage = new FarmerRegistration("Ravi", "9876543210", "ravi@example.com",
                new LocationSelection(rajasthan.id(), bundi.id(), rampur.id()), "harvest2026");

        assertEquals("districtId", assertThrows(ValidationException.class,
                () -> service.register(wrongDistrict)).fieldErrors().getFirst().field());
        assertEquals("villageId", assertThrows(ValidationException.class,
                () -> service.register(wrongVillage)).fieldErrors().getFirst().field());
        assertEquals(0, users.count());
    }

    @Test
    void aSwitchedOffVillageCannotBeChosen() {
        places.save(rampur.withActive(false));

        var ex = assertThrows(ValidationException.class, () -> service.register(valid()));

        assertEquals("villageId", ex.fieldErrors().getFirst().field());
    }
}
