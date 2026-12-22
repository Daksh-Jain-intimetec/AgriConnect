package com.agriconnect.payment.persistence;

import com.agriconnect.payment.domain.Payment;
import com.agriconnect.payment.domain.PaymentRepository;
import com.agriconnect.payment.domain.PaymentSearch;
import com.agriconnect.payment.domain.PaymentStatus;
import com.agriconnect.payment.domain.PaymentStatusChange;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPaymentRepository implements PaymentRepository {

    private final PaymentJpaRepository jpa;
    private final PaymentStatusHistoryJpaRepository history;
    private final Clock clock;

    public JpaPaymentRepository(PaymentJpaRepository jpa, PaymentStatusHistoryJpaRepository history, Clock clock) {
        this.jpa = jpa;
        this.history = history;
        this.clock = clock;
    }

    @Override
    public Optional<Payment> findById(long id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Payment> lockById(long id) {
        return jpa.lockById(id).map(this::toDomain);
    }

    @Override
    public Optional<Payment> findByProcurement(long procurementId) {
        return jpa.findByProcurementId(procurementId).map(this::toDomain);
    }

    @Override
    public List<Payment> findByProcurements(Collection<Long> procurementIds) {
        return procurementIds.isEmpty() ? List.of()
                : jpa.findByProcurementIdIn(procurementIds).stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsByReference(String reference) {
        return jpa.existsByReference(reference);
    }

    @Override
    public Payment create(Payment p, PaymentStatusChange opening) {
        PaymentEntity saved = jpa.saveAndFlush(new PaymentEntity(p.procurementId(), p.centreId(), p.farmerId(),
                p.reference(), p.amount().amount(), p.status().name(), local(p.createdAt())));
        saveChange(saved.getId(), opening);
        return toDomain(saved);
    }

    @Override
    public boolean update(Payment p, PaymentStatus expected, PaymentStatusChange change) {
        int rows = jpa.changeStatus(p.id(), expected.name(), p.status().name(), p.attempts(), p.transactionRef(),
                local(p.updatedAt()), local(p.completedAt()));
        if (rows != 1) {
            return false;
        }
        saveChange(p.id(), change);
        return true;
    }

    @Override
    public Optional<PaymentStatusChange> findChange(long paymentId, String idempotencyKey) {
        return history.findByPaymentIdAndIdempotencyKey(paymentId, idempotencyKey).map(this::toDomain);
    }

    @Override
    public List<PaymentStatusChange> history(long paymentId) {
        return history.findByPaymentIdOrderByChangedAtAscIdAsc(paymentId).stream().map(this::toDomain).toList();
    }

    @Override
    public Page<Payment> search(PaymentSearch search, PageRequest pageRequest) {
        var page = jpa.search(search.centreId(), search.farmerId(),
                search.status() == null ? null : search.status().name(),
                org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size()));
        return new Page<>(page.getContent().stream().map(this::toDomain).toList(), pageRequest.page(),
                pageRequest.size(), page.getTotalElements());
    }

    @Override
    public Map<PaymentStatus, Totals> totalsByStatus(Long centreId) {
        Map<PaymentStatus, Totals> totals = new EnumMap<>(PaymentStatus.class);
        for (PaymentStatus status : PaymentStatus.values()) {
            totals.put(status, new Totals(0, Money.ZERO));
        }
        for (Object[] row : jpa.totals(centreId)) {
            totals.put(PaymentStatus.valueOf((String) row[0]),
                    new Totals(((Number) row[1]).longValue(), Money.of((BigDecimal) row[2])));
        }
        return totals;
    }

    private void saveChange(long paymentId, PaymentStatusChange c) {
        history.save(new PaymentStatusHistoryEntity(paymentId, c.from() == null ? null : c.from().name(), c.to().name(),
                c.idempotencyKey(), c.actorId(), c.note(), local(c.changedAt())));
    }

    private Payment toDomain(PaymentEntity e) {
        return new Payment(e.getId(), e.getProcurementId(), e.getCentreId(), e.getFarmerId(), e.getReference(),
                Money.of(e.getAmount()), PaymentStatus.valueOf(e.getStatus()), e.getAttemptCount(),
                e.getTransactionRef(), instant(e.getCreatedAt()), instant(e.getUpdatedAt()), instant(e.getCompletedAt()));
    }

    private PaymentStatusChange toDomain(PaymentStatusHistoryEntity e) {
        return new PaymentStatusChange(e.getId(), e.getPaymentId(),
                e.getFromStatus() == null ? null : PaymentStatus.valueOf(e.getFromStatus()),
                PaymentStatus.valueOf(e.getToStatus()), e.getIdempotencyKey(), e.getActorId(), e.getNote(),
                instant(e.getChangedAt()));
    }

    private LocalDateTime local(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
    }

    private Instant instant(LocalDateTime time) {
        return time == null ? null : time.atZone(clock.getZone()).toInstant();
    }
}
