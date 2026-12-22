package com.agriconnect.payment.web;

import com.agriconnect.payment.domain.Payment;
import com.agriconnect.payment.domain.PaymentRepository;
import com.agriconnect.payment.domain.PaymentStatus;
import com.agriconnect.payment.domain.PaymentStatusChange;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record PaymentView(long id, long procurementId, String reference, BigDecimal amount, String status,
                              int attempts, String transactionRef, boolean simulated, Instant createdAt,
                              Instant updatedAt, Instant completedAt, List<String> nextStatuses) {
        public static PaymentView from(Payment p) {
            return new PaymentView(p.id(), p.procurementId(), p.reference(), p.amount().amount(), p.status().name(),
                    p.attempts(), p.transactionRef(), true, p.createdAt(), p.updatedAt(), p.completedAt(),
                    p.status().next().stream().map(Enum::name).toList());
        }
    }

    public record HistoryView(String fromStatus, String toStatus, String note, Instant changedAt) {
        public static HistoryView from(PaymentStatusChange c) {
            return new HistoryView(c.from() == null ? null : c.from().name(), c.to().name(), c.note(), c.changedAt());
        }
    }

    public record PaymentDetailView(PaymentView payment, List<HistoryView> history, boolean canUpdate) {
    }

    public record TotalsView(long count, BigDecimal amount) {
    }

    public record CentrePaymentsView(List<PaymentView> items, int page, int size, long totalItems, int totalPages,
                                     Map<String, TotalsView> totals, boolean canUpdate) {
    }

    public record StatusChangeRequest(PaymentStatus status, String idempotencyKey, String note) {
    }

    static Map<String, TotalsView> totals(Map<PaymentStatus, PaymentRepository.Totals> totals) {
        Map<String, TotalsView> view = new LinkedHashMap<>();
        totals.forEach((status, t) -> view.put(status.name(), new TotalsView(t.count(), t.amount().amount())));
        return view;
    }
}
