package com.agriconnect.booking.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Quantity;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class BookingRulesTest {

    private static Booking booking(BookingStatus status) {
        return new Booking(1L, "AC-ABCDEFGH", 1, 1, 1, 1, LocalDate.of(2026, 12, 10), Quantity.of("10"), status, null, null);
    }

    @Test
    void onlyDocumentedTransitionsAreAllowed() {
        assertEquals(BookingStatus.CHECKED_IN, booking(BookingStatus.CONFIRMED).moveTo(BookingStatus.CHECKED_IN).status());
        assertEquals(BookingStatus.INSPECTED, booking(BookingStatus.CHECKED_IN).moveTo(BookingStatus.INSPECTED).status());
        assertThrows(ConflictException.class, () -> booking(BookingStatus.CANCELLED).moveTo(BookingStatus.CONFIRMED));
        assertThrows(ConflictException.class, () -> booking(BookingStatus.CONFIRMED).moveTo(BookingStatus.INSPECTED));
        assertThrows(ConflictException.class, () -> booking(BookingStatus.CHECKED_IN).moveTo(BookingStatus.CANCELLED));
        assertThrows(ConflictException.class, () -> booking(BookingStatus.NO_SHOW).moveTo(BookingStatus.CHECKED_IN));
    }

    @Test
    void farmerMayCancelUntilTheCutOff() {
        var policy = new CancellationPolicy(12);
        LocalDateTime start = LocalDateTime.of(2026, 12, 10, 10, 0);

        assertTrue(policy.farmerMayCancel(start, LocalDateTime.of(2026, 12, 9, 22, 0)));
        assertFalse(policy.farmerMayCancel(start, LocalDateTime.of(2026, 12, 9, 22, 1)));
        assertTrue(new CancellationPolicy(0).farmerMayCancel(start, start));
    }

    @Test
    void referencesAreReadableAndDistinct() {
        var random = new SplittableRandom(1);
        var seen = new HashSet<String>();
        for (int i = 0; i < 1000; i++) {
            String ref = BookingReference.generate(random);
            assertTrue(ref.matches("AC-[A-HJ-NP-Z2-9]{8}"), ref);
            seen.add(ref);
        }
        assertEquals(1000, seen.size());
    }

    @Test
    void typedReferencesAreNormalised() {
        assertEquals("AC-7KQ2M9XD", BookingReference.normalise(" ac-7kq2m9xd "));
        assertEquals("AC-7KQ2M9XD", BookingReference.normalise("7kq2m9xd"));
        assertNull(BookingReference.normalise("AC-123"));
        assertNull(BookingReference.normalise("AC-0OI1ABCD"));
    }
}
