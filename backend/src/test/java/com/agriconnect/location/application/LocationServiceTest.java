package com.agriconnect.location.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.location.domain.District;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.location.domain.State;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.InMemoryLocationRepository;
import com.agriconnect.support.RecordingAuditRecorder;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LocationServiceTest {

    private static final AuthenticatedUser ADMIN = new AuthenticatedUser(1L, "admin@example.test", Set.of(Role.ADMIN));

    private final InMemoryLocationRepository places = new InMemoryLocationRepository();
    private final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    private final LocationService service = new LocationService(places, audit);

    private final State ap = places.save(State.create("Andhra Pradesh"));
    private final District kurnool = places.save(District.create(ap.id(), "Kurnool"));

    @Test
    void bulkVillagesSkipNamesAlreadyInTheDistrict() {
        service.addVillages(ADMIN, kurnool.id(), "Nandyal\nDhone");

        var result = service.addVillages(ADMIN, kurnool.id(), "dhone, Allagadda\nNandyal ");

        assertEquals(List.of("Allagadda"), result.added());
        assertEquals(List.of("dhone", "Nandyal"), result.skipped());
        assertEquals(List.of("Allagadda", "Dhone", "Nandyal"),
                service.villages(kurnool.id(), false).stream().map(v -> v.name()).toList());
        assertEquals(List.of("VILLAGES_ADDED", "VILLAGES_ADDED"), audit.actions());
    }

    @Test
    void anEmptyBulkListIsRejected() {
        assertThrows(ValidationException.class, () -> service.addVillages(ADMIN, kurnool.id(), " \n , "));
    }

    @Test
    void duplicateNamesAreRefusedWhateverTheCase() {
        assertThrows(ConflictException.class, () -> service.addState(ADMIN, "andhra pradesh"));
        assertThrows(ConflictException.class, () -> service.addDistrict(ADMIN, ap.id(), "KURNOOL"));
    }

    @Test
    void switchedOffPlacesDisappearFromPicklistsAndCannotBeChosen() {
        var dhone = service.addVillages(ADMIN, kurnool.id(), "Dhone").added();
        long dhoneId = service.villages(kurnool.id(), true).getFirst().id();
        service.updateVillage(ADMIN, dhoneId, null, false);

        assertEquals(List.of(), service.villages(kurnool.id(), false));
        assertEquals(1, service.villages(kurnool.id(), true).size());
        var ex = assertThrows(ValidationException.class,
                () -> service.resolve(new LocationSelection(ap.id(), kurnool.id(), dhoneId), true));
        assertEquals("villageId", ex.fieldErrors().getFirst().field());
        assertEquals(List.of("Dhone"), dhone);
    }

    @Test
    void aCentreMayLeaveTheVillageOutButAFarmerMayNot() {
        var place = service.resolve(new LocationSelection(ap.id(), kurnool.id(), null), false);
        assertEquals("Kurnool, Andhra Pradesh", place.label());
        assertThrows(ValidationException.class,
                () -> service.resolve(new LocationSelection(ap.id(), kurnool.id(), null), true));
    }
}
