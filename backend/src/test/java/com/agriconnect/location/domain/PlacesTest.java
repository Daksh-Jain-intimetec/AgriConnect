package com.agriconnect.location.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ValidationException;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlacesTest {

    @Test
    void pastedVillageNamesAreSplitTrimmedAndDeduplicated() {
        assertEquals(List.of("Nandyal", "dhone rural", "Allagadda"),
                Places.splitNames(" Nandyal \n dhone   rural,Dhone Rural\r\n\nnandyal, Allagadda ,"));
        assertEquals(List.of(), Places.splitNames(null));
    }

    @Test
    void namesAreCleanedAndChecked() {
        assertEquals("Dhone Rural", Village.create(1, "  Dhone    Rural ").name());
        assertThrows(ValidationException.class, () -> Village.create(1, " "));
        assertThrows(ValidationException.class, () -> State.create("<script>"));
        assertThrows(ValidationException.class, () -> District.create(1, "x".repeat(81)));
    }

    @Test
    void aPlaceLabelLeavesOutTheVillageWhenThereIsNone() {
        assertEquals("Nandyal, Kurnool, Andhra Pradesh",
                new LocationRef(1, "Andhra Pradesh", 2, "Kurnool", 3L, "Nandyal").label());
        assertEquals("Kurnool, Andhra Pradesh", new LocationRef(1, "Andhra Pradesh", 2, "Kurnool", null, null).label());
    }
}
