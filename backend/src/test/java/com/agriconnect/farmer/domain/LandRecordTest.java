package com.agriconnect.farmer.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.TestPlaces;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LandRecordTest {

    private static final Instant NOW = Instant.parse("2026-12-09T03:30:00Z");
    private final LandRecord record = LandRecord.declare(1L, "SY-45/2", TestPlaces.NANDYAL, "Near the tank",
            new BigDecimal("2.50"), NOW);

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

    @Test
    void aVillageAndAnAddressAreRequired() {
        var noVillage = assertThrows(ValidationException.class, () -> LandRecord.declare(1L, "SY-1",
                TestPlaces.KURNOOL, "Road", BigDecimal.ONE, NOW));
        assertEquals("villageId", noVillage.fieldErrors().getFirst().field());
        var noAddress = assertThrows(ValidationException.class, () -> LandRecord.declare(1L, "SY-1",
                TestPlaces.NANDYAL, " ", BigDecimal.ONE, NOW));
        assertEquals("address", noAddress.fieldErrors().getFirst().field());
    }

    @Test
    void anAdminVerifiesOnlyAPendingRecord() {
        LandRecord verified = record.approve(9L, NOW);

        assertTrue(verified.isVerified());
        assertEquals(9L, verified.reviewedBy());
        assertThrows(ConflictException.class, () -> verified.approve(9L, NOW));
        assertThrows(ConflictException.class, () -> verified.reject(9L, "Blurred", NOW));
        assertThrows(ConflictException.class, verified::requireOpenForDocuments);
    }

    @Test
    void aRejectionNeedsAReasonAndCanBeCorrectedAndSentAgain() {
        assertThrows(ValidationException.class, () -> record.reject(9L, " ", NOW));
        LandRecord rejected = record.reject(9L, "Survey number does not match the document.", NOW);

        assertEquals(VerificationStatus.REJECTED, rejected.verificationStatus());
        assertThrows(ConflictException.class, () -> record.resubmit("x", NOW));

        LandRecord again = rejected.resubmit("Plot 4, near the tank", NOW.plusSeconds(60));
        assertEquals(VerificationStatus.PENDING, again.verificationStatus());
        assertEquals("Plot 4, near the tank", again.address());
        assertNull(again.rejectionReason());
        assertNull(again.reviewedBy());
    }
}
