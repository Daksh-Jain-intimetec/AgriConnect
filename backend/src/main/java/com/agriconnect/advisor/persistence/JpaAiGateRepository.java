package com.agriconnect.advisor.persistence;

import com.agriconnect.advisor.domain.AiGateRepository;
import com.agriconnect.advisor.domain.AiGateStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAiGateRepository implements AiGateRepository {

    private final AiGateJpaRepository jpa;
    private final Clock clock;

    public JpaAiGateRepository(AiGateJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public Optional<AiGateStatus> find(long centreId) {
        return jpa.findById(centreId).map(this::toDomain);
    }

    @Override
    public List<AiGateStatus> findAll(Collection<Long> centreIds) {
        return centreIds.isEmpty() ? List.of() : jpa.findAllById(centreIds).stream().map(this::toDomain).toList();
    }

    @Override
    public AiGateStatus save(AiGateStatus s) {
        AiGateEntity entity = jpa.findById(s.centreId()).orElseGet(() -> new AiGateEntity(s.centreId()));
        entity.apply((int) Math.min(Integer.MAX_VALUE, s.completedBookings()), s.threshold(), s.reached(),
                s.adminDisabled(), local(s.enabledAt()), local(s.lastCountedAt()), LocalDateTime.now(clock));
        return toDomain(jpa.save(entity));
    }

    @Override
    public Map<Long, Long> completedBookingsByCentre() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : jpa.completedByCentre()) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private AiGateStatus toDomain(AiGateEntity e) {
        return new AiGateStatus(e.getCentreId(), e.getCompletedBookingCount(), e.getThreshold(), e.isEnabled(),
                e.isAdminDisabled(), instant(e.getEnabledAt()), instant(e.getLastCountedAt()));
    }

    private LocalDateTime local(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime time) {
        return time == null ? null : time.atZone(clock.getZone()).toInstant();
    }
}
