package com.agriconnect.procurement.web;

import com.agriconnect.booking.web.BookingDtos.BookingView;
import com.agriconnect.payment.web.PaymentDtos.PaymentView;
import com.agriconnect.procurement.application.ProcurementQueryService.BookingOutcome;
import com.agriconnect.procurement.application.ProcurementQueryService.ProcurementItem;
import com.agriconnect.procurement.domain.DeductionLine;
import com.agriconnect.procurement.domain.Procurement;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProcurementDtos {

    private ProcurementDtos() {
    }

    public record DeductionView(String code, String label, String type, BigDecimal value, BigDecimal amount) {
        static DeductionView from(DeductionLine d) {
            return new DeductionView(d.code(), d.label(), d.type().name(), d.value(), d.amount().amount());
        }
    }

    /** The stored snapshot (FR-8.6): later rate changes never alter these numbers. */
    public record ProcurementView(long id, long bookingId, String status, LocalDate procurementDate,
                                  BigDecimal acceptedQuantity, BigDecimal approvedQuantity, String adjustmentReason,
                                  BigDecimal ratePerUnit, long rateConfigId, BigDecimal grossAmount,
                                  List<DeductionView> deductions, BigDecimal totalDeductions, BigDecimal netAmount,
                                  Instant preparedAt, Instant decidedAt, String decisionReason) {
        public static ProcurementView from(Procurement p) {
            var a = p.amounts();
            return new ProcurementView(p.id(), p.bookingId(), p.status().name(), p.procurementDate(),
                    p.acceptedQuantity().value(), a.quantity().value(), p.adjustmentReason(), a.ratePerUnit().amount(),
                    p.rateConfigId(), a.gross().amount(), a.deductions().stream().map(DeductionView::from).toList(),
                    a.totalDeductions().amount(), a.net().amount(), p.createdAt(), p.decidedAt(), p.decisionReason());
        }
    }

    public record ProcurementItemView(ProcurementView procurement, BookingView booking, PaymentView payment) {
        public static ProcurementItemView from(ProcurementItem item) {
            return new ProcurementItemView(ProcurementView.from(item.procurement()),
                    item.booking() == null ? null : BookingView.from(item.booking()),
                    item.payment().map(PaymentView::from).orElse(null));
        }
    }

    public record OutcomeView(ProcurementView procurement, PaymentView payment, boolean canPrepare, boolean canDecide) {
        public static OutcomeView from(BookingOutcome o) {
            return new OutcomeView(o.procurement().map(ProcurementView::from).orElse(null),
                    o.payment().map(PaymentView::from).orElse(null), o.actions().canPrepare(), o.actions().canDecide());
        }
    }

    public record PrepareRequest(Long bookingId, BigDecimal approvedQuantity, String adjustmentReason) {
    }

    public record ApproveRequest(BigDecimal approvedQuantity, String adjustmentReason) {
    }

    public record DeclineRequest(String reason) {
    }
}
