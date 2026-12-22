package com.agriconnect.support;

import com.agriconnect.payment.domain.Payment;
import com.agriconnect.payment.domain.PaymentRepository;
import com.agriconnect.payment.domain.PaymentSearch;
import com.agriconnect.payment.domain.PaymentStatus;
import com.agriconnect.payment.domain.PaymentStatusChange;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<Long, Payment> store = new LinkedHashMap<>();
    public final List<PaymentStatusChange> changes = new ArrayList<>();
    private long nextId = 1;

    @Override
    public Optional<Payment> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Payment> lockById(long id) {
        return findById(id);
    }

    @Override
    public Optional<Payment> findByProcurement(long procurementId) {
        return store.values().stream().filter(p -> p.procurementId() == procurementId).findFirst();
    }

    @Override
    public List<Payment> findByProcurements(Collection<Long> procurementIds) {
        return store.values().stream().filter(p -> procurementIds.contains(p.procurementId())).toList();
    }

    @Override
    public boolean existsByReference(String reference) {
        return store.values().stream().anyMatch(p -> p.reference().equals(reference));
    }

    @Override
    public Payment create(Payment p, PaymentStatusChange opening) {
        Payment stored = new Payment(nextId++, p.procurementId(), p.centreId(), p.farmerId(), p.reference(), p.amount(),
                p.status(), p.attempts(), p.transactionRef(), p.createdAt(), p.updatedAt(), p.completedAt());
        store.put(stored.id(), stored);
        changes.add(withPayment(opening, stored.id()));
        return stored;
    }

    @Override
    public boolean update(Payment changed, PaymentStatus expected, PaymentStatusChange change) {
        Payment current = store.get(changed.id());
        if (current == null || current.status() != expected) {
            return false;
        }
        store.put(changed.id(), changed);
        changes.add(withPayment(change, changed.id()));
        return true;
    }

    @Override
    public Optional<PaymentStatusChange> findChange(long paymentId, String idempotencyKey) {
        return changes.stream().filter(c -> c.paymentId() == paymentId && idempotencyKey.equals(c.idempotencyKey()))
                .findFirst();
    }

    @Override
    public List<PaymentStatusChange> history(long paymentId) {
        return changes.stream().filter(c -> c.paymentId() == paymentId).toList();
    }

    @Override
    public Page<Payment> search(PaymentSearch s, PageRequest pageRequest) {
        List<Payment> all = store.values().stream()
                .filter(p -> s.centreId() == null || p.centreId() == s.centreId())
                .filter(p -> s.farmerId() == null || p.farmerId() == s.farmerId())
                .filter(p -> s.status() == null || p.status() == s.status())
                .sorted(Comparator.comparing(Payment::id).reversed()).toList();
        return InMemoryPages.page(all, pageRequest);
    }

    @Override
    public Map<PaymentStatus, Totals> totalsByStatus(Long centreId) {
        Map<PaymentStatus, Totals> totals = new EnumMap<>(PaymentStatus.class);
        store.values().stream().filter(p -> centreId == null || p.centreId() == centreId).forEach(p ->
                totals.merge(p.status(), new Totals(1, p.amount()),
                        (a, b) -> new Totals(a.count() + b.count(), a.amount().plus(b.amount()))));
        return totals;
    }

    private static PaymentStatusChange withPayment(PaymentStatusChange c, long paymentId) {
        return new PaymentStatusChange((long) 0, paymentId, c.from(), c.to(), c.idempotencyKey(), c.actorId(),
                c.note(), c.changedAt());
    }

}
