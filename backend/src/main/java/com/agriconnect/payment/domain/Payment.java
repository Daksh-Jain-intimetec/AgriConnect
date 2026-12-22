package com.agriconnect.payment.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Money;
import java.time.Instant;
import java.util.Locale;

/**
 * The simulated payment for one approved procurement (Module 9). No bank or gateway is involved: an authorised
 * user records each status change by hand, and COMPLETED gets a simulated transaction reference.
 */
public record Payment(Long id, long procurementId, long centreId, long farmerId, String reference, Money amount,
                      PaymentStatus status, int attempts, String transactionRef, Instant createdAt, Instant updatedAt,
                      Instant completedAt) {

    public static Payment open(long procurementId, long centreId, long farmerId, String reference, Money amount,
                               Instant now) {
        return new Payment(null, procurementId, centreId, farmerId, reference, amount, PaymentStatus.PENDING, 0, null,
                now, now, null);
    }

    /**
     * Applies a status change. Each move to PROCESSING is a new attempt (FR-9.6) and is refused once the configured
     * number of attempts is used up.
     */
    public Payment moveTo(PaymentStatus target, int maxAttempts, String simulatedTransactionRef, Instant now) {
        if (!status.canMoveTo(target)) {
            throw new ConflictException("INVALID_PAYMENT_TRANSITION",
                    "A " + describe(status) + " payment cannot become " + describe(target) + ".");
        }
        int attemptCount = attempts;
        if (target == PaymentStatus.PROCESSING) {
            if (attempts >= maxAttempts) {
                throw new ConflictException("MAX_ATTEMPTS", "This payment has used all " + maxAttempts
                        + " attempts. Put it on hold and review it, or ask an admin to allow more attempts.");
            }
            attemptCount++;
        }
        boolean completing = target == PaymentStatus.COMPLETED;
        return new Payment(id, procurementId, centreId, farmerId, reference, amount, target, attemptCount,
                completing ? simulatedTransactionRef : transactionRef, createdAt, now, completing ? now : completedAt);
    }

    private static String describe(PaymentStatus value) {
        return value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
