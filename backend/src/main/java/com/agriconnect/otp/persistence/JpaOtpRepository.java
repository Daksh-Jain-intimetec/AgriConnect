package com.agriconnect.otp.persistence;

import com.agriconnect.otp.domain.OtpChallenge;
import com.agriconnect.otp.domain.OtpPurpose;
import com.agriconnect.otp.domain.OtpRepository;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public class JpaOtpRepository implements OtpRepository {


    private final OtpChallengeJpaRepository jpa;
    private final Clock clock;

    public JpaOtpRepository(OtpChallengeJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<OtpChallenge> latest(long userId, OtpPurpose purpose) {
        return jpa.findFirstByUserIdAndPurposeOrderByCreatedAtDescIdDesc(userId, purpose.name()).map(this::toDomain);
    }

    @Override
    public int countIssuedSince(long userId, OtpPurpose purpose, Instant since) {
        return jpa.countByUserIdAndPurposeAndCreatedAtGreaterThanEqual(userId, purpose.name(), local(since));
    }

    @Override
    public OtpChallenge save(OtpChallenge c) {
        OtpChallengeEntity entity = c.id() == null
                ? new OtpChallengeEntity(c.userId(), c.purpose().name(), c.mobile(), c.codeHash(), local(c.expiresAt()),
                        local(c.createdAt()))
                : jpa.findById(c.id()).orElseThrow(() -> new NotFoundException("One-time password", c.id()));
        entity.setAttempts(c.attempts());
        entity.setConsumedAt(c.consumedAt() == null ? null : local(c.consumedAt()));
        return toDomain(jpa.save(entity));
    }

    private LocalDateTime local(Instant instant) {
        return LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime value) {
        return value == null ? null : value.atZone(clock.getZone()).toInstant();
    }

    private OtpChallenge toDomain(OtpChallengeEntity e) {
        return new OtpChallenge(e.getId(), e.getUserId(), OtpPurpose.valueOf(e.getPurpose()), e.getMobile(),
                e.getCodeHash(), e.getAttempts(), instant(e.getExpiresAt()), instant(e.getConsumedAt()),
                instant(e.getCreatedAt()));
    }
}
