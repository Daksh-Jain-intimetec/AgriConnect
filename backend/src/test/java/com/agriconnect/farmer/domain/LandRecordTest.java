package com.agriconnect.farmer.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class LandRecordTest {

    private final LandRecord record = new LandRecord(10L, 1L, "SY-45/2", "Rampur", new BigDecimal("2.50"),
            VerificationStatus.PENDING, true);

    @Test
    void anotherFarmerCannotActOnTheRecord() {
        assertThrows(ForbiddenException.class, () -> record.requireOwnedBy(2L));
        assertDoesNotThrow(() -> record.requireOwnedBy(1L));
    }

    @Test
    void removingKeepsTheRecordButMarksItInactive() {
        LandRecord removed = record.deactivate();

        assertFalse(removed.active());
        assertThrows(ConflictException.class, removed::deactivate);
    }
}
