package com.agriconnect.payment.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Money;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaymentTest {

    private static final Instant NOW = Instant.parse("2026-12-09T05:00:00Z");

    private static Payment pending() {
        return Payment.open(1, 1, 1, "PAY-ABCDEFGHJK", Money.of("1000"), NOW);
    }

    @Test
    void completedIsFinal() {
        assertTrue(PaymentStatus.COMPLETED.next().isEmpty());
        assertFalse(PaymentStatus.PENDING.canMoveTo(PaymentStatus.COMPLETED));
    }

    @Test
    void completingGivesASimulatedTransactionReference() {
        var done = pending().moveTo(PaymentStatus.PROCESSING, 3, "SIM-1", NOW)
                .moveTo(PaymentStatus.COMPLETED, 3, "SIM-2", NOW.plusSeconds(60));
        assertEquals("SIM-2", done.transactionRef());
        assertNotNull(done.completedAt());
        assertEquals(1, done.attempts());
    }

    @Test
    void processingIsLimitedToTheMaximumAttempts() {
        var p = pending();
        for (int i = 0; i < 2; i++) {
            p = p.moveTo(PaymentStatus.PROCESSING, 2, null, NOW).moveTo(PaymentStatus.FAILED, 2, null, NOW);
        }
        assertNull(p.transactionRef());
        Payment exhausted = p;
        var ex = assertThrows(ConflictException.class, () -> exhausted.moveTo(PaymentStatus.PROCESSING, 2, null, NOW));
        assertEquals("MAX_ATTEMPTS", ex.code());
    }

    @Test
    void refusesInvalidMoves() {
        var ex = assertThrows(ConflictException.class, () -> pending().moveTo(PaymentStatus.FAILED, 3, null, NOW));
        assertEquals("INVALID_PAYMENT_TRANSITION", ex.code());
    }
}
