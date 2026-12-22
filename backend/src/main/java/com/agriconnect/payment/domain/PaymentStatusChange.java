package com.agriconnect.payment.domain;

import java.time.Instant;

/** One row of a payment's status history. The idempotency key is unique per payment (FR-9.5). */
public record PaymentStatusChange(Long id, long paymentId, PaymentStatus from, PaymentStatus to, String idempotencyKey,
                                  long actorId, String note, Instant changedAt) {
}
