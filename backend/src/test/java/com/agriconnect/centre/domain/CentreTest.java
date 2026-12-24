package com.agriconnect.centre.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.TestPlaces;
import org.junit.jupiter.api.Test;

class CentreTest {

    @Test
    void codesAreIssuedFromTheSequence() {
        assertEquals("INPC00001", Centre.codeFor(1));
        assertEquals("INPC00042", Centre.codeFor(42));
        assertEquals("INPC100000", Centre.codeFor(100_000));
        assertThrows(IllegalArgumentException.class, () -> Centre.codeFor(0));
    }

    @Test
    void nameAndAddressAreRequired() {
        var ex = assertThrows(ValidationException.class,
                () -> Centre.create("INPC00001", " ", TestPlaces.KURNOOL, ""));
        assertEquals(2, ex.fieldErrors().size());
    }

    @Test
    void theDistrictComesFromThePlace() {
        Centre centre = Centre.create("INPC00001", "Kurnool Yard", TestPlaces.KURNOOL, "NH44");
        assertEquals("Kurnool", centre.district());
        assertEquals(10, centre.districtId());
    }
}
