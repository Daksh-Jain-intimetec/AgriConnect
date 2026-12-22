package com.agriconnect.procurement.domain;

import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * The purchase of a booking's accepted produce (Module 8). The rate, quantity, deductions and amounts are a
 * snapshot (FR-8.6): later rate changes never alter it. The approved quantity starts as the accepted quantity and
 * may only be lowered, with a recorded reason (FR-8.2).
 */
public record Procurement(Long id, long bookingId, long inspectionId, long centreId, long cropId, long farmerId,
                          LocalDate procurementDate, Quantity acceptedQuantity, long rateConfigId,
                          AmountCalculation amounts, String adjustmentReason, ProcurementStatus status,
                          long createdBy, Instant createdAt, Long decidedBy, Instant decidedAt, String decisionReason) {

    public static final int MAX_REASON = 300;

    public static Procurement prepare(Inspection inspection, long centreId, long cropId, long farmerId,
                                      long rateConfigId, AmountCalculation amounts, String adjustmentReason,
                                      LocalDate date, long preparedBy, Instant now) {
        requireEligible(inspection);
        String reason = checkQuantity(inspection.acceptedQuantity(), amounts.quantity(), adjustmentReason);
        return new Procurement(null, inspection.bookingId(), inspection.id(), centreId, cropId, farmerId, date,
                inspection.acceptedQuantity(), rateConfigId, amounts, reason, ProcurementStatus.PENDING_APPROVAL,
                preparedBy, now, null, null, null);
    }

    /** FR-7.6: only accepted or partially accepted produce can be procured. */
    public static void requireEligible(Inspection inspection) {
        if (inspection.decision() == InspectionDecision.REJECTED || inspection.acceptedQuantity().isZero()) {
            throw new ConflictException("NOT_ELIGIBLE", "Rejected produce cannot be procured.");
        }
    }

    /**
     * Approves with amounts recalculated at the rate in effect on the approval date. The approver may lower the
     * quantity further, again with a reason.
     */
    public Procurement approve(long rateId, AmountCalculation recalculated, String newAdjustmentReason, LocalDate date,
                               long approverId, Instant now) {
        requireMove(ProcurementStatus.APPROVED);
        String reason = checkQuantity(acceptedQuantity, recalculated.quantity(),
                newAdjustmentReason == null || newAdjustmentReason.isBlank() ? adjustmentReason : newAdjustmentReason);
        return new Procurement(id, bookingId, inspectionId, centreId, cropId, farmerId, date, acceptedQuantity, rateId,
                recalculated, reason, ProcurementStatus.APPROVED, createdBy, createdAt, approverId, now, null);
    }

    public Procurement reject(String reason, long deciderId, Instant now) {
        requireMove(ProcurementStatus.REJECTED);
        String why = trimToNull(reason);
        new Validator().required("reason", why, "Reason")
                .maxLength("reason", why, MAX_REASON, "Reason")
                .throwIfInvalid();
        return new Procurement(id, bookingId, inspectionId, centreId, cropId, farmerId, procurementDate,
                acceptedQuantity, rateConfigId, amounts, adjustmentReason, ProcurementStatus.REJECTED, createdBy,
                createdAt, deciderId, now, why);
    }

    /** Validates an approved quantity against the accepted one; returns the trimmed reason (null if none needed). */
    public static String checkQuantity(Quantity accepted, Quantity approved, String adjustmentReason) {
        String reason = trimToNull(adjustmentReason);
        boolean lowered = approved.compareTo(accepted) < 0;
        new Validator()
                .check(!approved.isZero(), "approvedQuantity", "Approved quantity must be greater than zero.")
                .check(!approved.isGreaterThan(accepted), "approvedQuantity",
                        "Approved quantity cannot be more than the accepted quantity (" + accepted + ").")
                .check(!lowered || reason != null, "adjustmentReason",
                        "Give a reason for approving less than the accepted quantity.")
                .maxLength("adjustmentReason", reason, MAX_REASON, "Reason")
                .throwIfInvalid();
        return lowered ? reason : null;
    }

    /** Parses an optional approved quantity from the request; null means "use the accepted quantity". */
    public static Quantity approvedQuantity(BigDecimal requested, Quantity fallback) {
        if (requested == null) {
            return fallback;
        }
        new Validator()
                .check(requested.signum() > 0, "approvedQuantity", "Approved quantity must be greater than zero.")
                .check(requested.scale() <= Quantity.SCALE, "approvedQuantity", "Use at most two decimal places.")
                .throwIfInvalid();
        return Quantity.of(requested);
    }

    private void requireMove(ProcurementStatus target) {
        if (!status.canMoveTo(target)) {
            throw new ConflictException("PROCUREMENT_DECIDED", "This procurement has already been "
                    + (status == ProcurementStatus.APPROVED ? "approved." : "declined."));
        }
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
