package com.agriconnect.support;

import com.agriconnect.otp.domain.OtpChallenge;
import com.agriconnect.otp.domain.OtpPurpose;
import com.agriconnect.otp.domain.OtpRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class InMemoryOtpRepository implements OtpRepository {

    private final List<OtpChallenge> rows = new ArrayList<>();
    private long nextId = 1;

    @Override
    public Optional<OtpChallenge> latest(long userId, OtpPurpose purpose) {
        return rows.stream().filter(c -> c.userId() == userId && c.purpose() == purpose)
                .max(Comparator.comparing(OtpChallenge::createdAt).thenComparing(OtpChallenge::id));
    }

    @Override
    public int countIssuedSince(long userId, OtpPurpose purpose, Instant since) {
        return (int) rows.stream().filter(c -> c.userId() == userId && c.purpose() == purpose)
                .filter(c -> !c.createdAt().isBefore(since)).count();
    }

    @Override
    public OtpChallenge save(OtpChallenge c) {
        OtpChallenge stored = new OtpChallenge(c.id() == null ? nextId++ : c.id(), c.userId(), c.purpose(), c.mobile(),
                c.codeHash(), c.attempts(), c.expiresAt(), c.consumedAt(), c.createdAt());
        rows.removeIf(r -> r.id().equals(stored.id()));
        rows.add(stored);
        return stored;
    }

    public List<OtpChallenge> all() {
        return List.copyOf(rows);
    }
}
