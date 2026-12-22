package com.agriconnect.payment.domain;

import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PaymentRepository {

    Optional<Payment> findById(long id);

    /** Reads the payment with a row lock, so concurrent updates of one payment run one after another. */
    Optional<Payment> lockById(long id);

    Optional<Payment> findByProcurement(long procurementId);

    List<Payment> findByProcurements(Collection<Long> procurementIds);

    boolean existsByReference(String reference);

    Payment create(Payment payment, PaymentStatusChange opening);

    /** Saves the change only if the payment is still in {@code expected} status, and writes the history row. */
    boolean update(Payment changed, PaymentStatus expected, PaymentStatusChange change);

    Optional<PaymentStatusChange> findChange(long paymentId, String idempotencyKey);

    List<PaymentStatusChange> history(long paymentId);

    Page<Payment> search(PaymentSearch search, PageRequest pageRequest);

    /** Number and total amount of payments in each status at a centre (or everywhere when centreId is null). */
    Map<PaymentStatus, Totals> totalsByStatus(Long centreId);

    record Totals(long count, Money amount) {
    }
}
