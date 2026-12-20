package com.agriconnect.centre.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ValidationException;
import org.junit.jupiter.api.Test;

class CentreTest {

    @Test
    void codeIsUpperCasedAndValidated() {
        assertEquals("KNL-01", Centre.create("knl-01", "Kurnool", "Kurnool", "Market yard").code());
        assertThrows(ValidationException.class, () -> Centre.create("-bad", "Kurnool", "Kurnool", "Yard"));
        assertThrows(ValidationException.class, () -> Centre.create("K L", "Kurnool", "Kurnool", "Yard"));
    }

    @Test
    void allDetailsAreRequired() {
        var ex = assertThrows(ValidationException.class, () -> Centre.create("", " ", null, ""));
        assertEquals(4, ex.fieldErrors().size());
    }
}
