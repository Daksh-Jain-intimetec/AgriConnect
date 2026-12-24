package com.agriconnect.otp.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * One code sent to one mobile number. Only a keyed hash of the code is kept. A challenge can be used once, until it
 * expires, and allows a limited number of wrong entries.
 */
public record OtpChallenge(Long id, long userId, OtpPurpose purpose, String mobile, String codeHash, int attempts,
                           Instant expiresAt, Instant consumedAt, Instant createdAt) {

    public OtpChallenge {
        Objects.requireNonNull(purpose);
        Objects.requireNonNull(mobile);
        Objects.requireNonNull(codeHash);
        Objects.requireNonNull(expiresAt);
        Objects.requireNonNull(createdAt);
    }

    public static OtpChallenge issue(long userId, OtpPurpose purpose, String mobile, String codeHash, Instant now,
                                     int validMinutes) {
        return new OtpChallenge(null, userId, purpose, mobile, codeHash, 0,
                now.plusSeconds(60L * validMinutes), null, now);
    }

    public enum Outcome { ACCEPTED, WRONG_CODE, EXPIRED, LOCKED, USED, NUMBER_CHANGED }

    /** Decides what an entered code means, without changing anything. */
    public Outcome check(String enteredHash, String currentMobile, Instant now, int maxAttempts) {
        if (consumedAt != null) {
            return Outcome.USED;
        }
        if (!mobile.equals(currentMobile)) {
            return Outcome.NUMBER_CHANGED;
        }
        if (!now.isBefore(expiresAt)) {
            return Outcome.EXPIRED;
        }
        if (attempts >= maxAttempts) {
            return Outcome.LOCKED;
        }
        return OtpCodes.sameHash(codeHash, enteredHash) ? Outcome.ACCEPTED : Outcome.WRONG_CODE;
    }

    public OtpChallenge failedAttempt() {
        return new OtpChallenge(id, userId, purpose, mobile, codeHash, attempts + 1, expiresAt, consumedAt, createdAt);
    }

    public OtpChallenge consume(Instant now) {
        return new OtpChallenge(id, userId, purpose, mobile, codeHash, attempts, expiresAt, now, createdAt);
    }

    public int attemptsLeft(int maxAttempts) {
        return Math.max(0, maxAttempts - attempts);
    }
}
