package com.agriconnect.procurement.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateConfigRepository;
import com.agriconnect.centre.domain.RateSchedule;
import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.inspection.domain.InspectionRepository;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.payment.application.PaymentService;
import com.agriconnect.payment.domain.Payment;
import com.agriconnect.procurement.domain.AmountCalculation;
import com.agriconnect.procurement.domain.Procurement;
import com.agriconnect.procurement.domain.ProcurementRepository;
import com.agriconnect.procurement.domain.ProcurementStatus;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Quantity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Procurement and approval (Module 8). Centre staff prepare a procurement from an eligible inspection; the centre's
 * manager or an admin approves or declines it. Approval takes the rate in effect that day, stores the snapshot,
 * completes the booking and opens the simulated payment, all in one transaction.
 */
@Service
public class ProcurementService {

    private final ProcurementRepository procurements;
    private final BookingRepository bookings;
    private final InspectionRepository inspections;
    private final RateConfigRepository rates;
    private final PaymentService payments;
    private final CentreAccessPolicy access;
    private final AuditRecorder audit;
    private final Notifier notifier;
    private final Clock clock;

    public ProcurementService(ProcurementRepository procurements, BookingRepository bookings,
                              InspectionRepository inspections, RateConfigRepository rates, PaymentService payments,
                              CentreAccessPolicy access, AuditRecorder audit, Notifier notifier, Clock clock) {
        this.procurements = procurements;
        this.bookings = bookings;
        this.inspections = inspections;
        this.rates = rates;
        this.payments = payments;
        this.access = access;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
    }

    /** Prepares a procurement for approval (FR-8.1 to FR-8.6). Officers and managers of the centre may do this. */
    @Transactional
    public Procurement prepare(AuthenticatedUser user, long bookingId, BigDecimal approvedQuantity,
                               String adjustmentReason) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        if (!access.permissions(user, booking.centreId()).canView()) {
            throw new NotFoundException("Booking", bookingId);
        }
        if (booking.status() != BookingStatus.INSPECTED) {
            throw new ConflictException("NOT_INSPECTED", "Only an inspected booking can be procured.");
        }
        Inspection inspection = latestInspection(bookingId);
        Procurement.requireEligible(inspection);
        if (procurements.findByBooking(bookingId).isPresent()) {
            throw new ConflictException("PROCUREMENT_EXISTS", "This booking already has a procurement.");
        }
        Quantity quantity = Procurement.approvedQuantity(approvedQuantity, inspection.acceptedQuantity());
        LocalDate today = LocalDate.now(clock);
        RateConfig rate = rateOn(booking, today);
        Procurement saved = procurements.create(Procurement.prepare(inspection, booking.centreId(), booking.cropId(),
                booking.farmerId(), rate.id(), AmountCalculation.calculateNetAmount(quantity, rate), adjustmentReason,
                today, user.userId(), clock.instant()));
        audit.record(AuditEntry.of(user.userId(), "PROCUREMENT_PREPARED", "Procurement", saved.id())
                .withChange(null, snapshot(saved)).withReason(saved.adjustmentReason()));
        notifier.toCentreManagers(booking.centreId(), NotificationCategory.PROCUREMENT, "Procurement awaiting approval",
                "Booking " + booking.reference() + ": " + saved.amounts().quantity() + " for Rs "
                        + saved.amounts().net() + " is ready for approval.", "/manager/approvals");
        return saved;
    }

    /**
     * Approves a prepared procurement (FR-8.8). The amounts are recalculated at the rate in effect today, so the
     * stored snapshot is exactly what was approved.
     */
    @Transactional
    public Approval approve(AuthenticatedUser user, long procurementId, BigDecimal approvedQuantity,
                            String adjustmentReason) {
        Procurement pending = load(user, procurementId);
        requireApprover(user, pending);
        Booking booking = bookings.findById(pending.bookingId()).orElseThrow();
        LocalDate today = LocalDate.now(clock);
        RateConfig rate = rateOn(booking, today);
        Quantity quantity = Procurement.approvedQuantity(approvedQuantity, pending.amounts().quantity());
        Procurement approved = pending.approve(rate.id(), AmountCalculation.calculateNetAmount(quantity, rate),
                adjustmentReason, today, user.userId(), clock.instant());
        save(approved);
        complete(booking, user, "Procured");
        Payment payment = payments.open(approved.id(), approved.centreId(), approved.farmerId(),
                approved.amounts().net(), user.userId());
        audit.record(AuditEntry.of(user.userId(), "PROCUREMENT_APPROVED", "Procurement", approved.id())
                .withChange(snapshot(pending), snapshot(approved)).withReason(approved.adjustmentReason()));
        notifier.toFarmer(approved.farmerId(), NotificationCategory.PROCUREMENT, "Your produce was procured",
                "Booking " + booking.reference() + ": " + approved.amounts().quantity() + " approved at Rs "
                        + approved.amounts().ratePerUnit() + " per unit. Payable Rs " + approved.amounts().net()
                        + ". Payment " + payment.reference() + " is pending.",
                "/farmer/results");
        return new Approval(approved, payment);
    }

    /** Declines a prepared procurement with a reason the farmer sees. The booking is then complete. */
    @Transactional
    public Procurement decline(AuthenticatedUser user, long procurementId, String reason) {
        Procurement pending = load(user, procurementId);
        requireApprover(user, pending);
        Procurement declined = pending.reject(reason, user.userId(), clock.instant());
        save(declined);
        Booking booking = bookings.findById(pending.bookingId()).orElseThrow();
        complete(booking, user, declined.decisionReason());
        audit.record(AuditEntry.of(user.userId(), "PROCUREMENT_DECLINED", "Procurement", declined.id())
                .withChange(Map.of("status", pending.status().name()), Map.of("status", declined.status().name()))
                .withReason(declined.decisionReason()));
        notifier.toFarmer(declined.farmerId(), NotificationCategory.PROCUREMENT, "Procurement declined",
                "Booking " + booking.reference() + " was not procured. Reason: " + declined.decisionReason(),
                "/farmer/results");
        return declined;
    }

    private Procurement load(AuthenticatedUser user, long procurementId) {
        Procurement procurement = procurements.findById(procurementId)
                .orElseThrow(() -> new NotFoundException("Procurement", procurementId));
        if (!access.permissions(user, procurement.centreId()).canView()) {
            throw new NotFoundException("Procurement", procurementId);
        }
        return procurement;
    }

    private void requireApprover(AuthenticatedUser user, Procurement procurement) {
        if (!access.permissions(user, procurement.centreId()).canManage()) {
            throw new ForbiddenException("Only the centre's manager or an admin can approve or decline procurement.");
        }
        if (procurement.status() != ProcurementStatus.PENDING_APPROVAL) {
            throw new ConflictException("PROCUREMENT_DECIDED", "This procurement has already been decided.");
        }
    }

    private void save(Procurement changed) {
        if (!procurements.update(changed, ProcurementStatus.PENDING_APPROVAL)) {
            throw new ConflictException("PROCUREMENT_CHANGED", "Someone else just decided this procurement. Reload.");
        }
    }

    private void complete(Booking booking, AuthenticatedUser user, String reason) {
        if (!bookings.changeStatus(booking.moveTo(BookingStatus.COMPLETED), BookingStatus.INSPECTED, user.userId(),
                reason)) {
            throw new ConflictException("BOOKING_CHANGED", "This booking was changed by someone else. Reload.");
        }
    }

    private Inspection latestInspection(long bookingId) {
        return inspections.findByBooking(bookingId).stream().max(Comparator.comparingInt(Inspection::attempt))
                .orElseThrow(() -> new ConflictException("NOT_INSPECTED", "This booking has no inspection."));
    }

    /** FR-8.3: the effective rate for the centre and crop on the procurement date. */
    private RateConfig rateOn(Booking booking, LocalDate date) {
        return new RateSchedule(rates.findByCentreAndCrop(booking.centreId(), booking.cropId())).rateOn(date)
                .orElseThrow(() -> new ConflictException("NO_RATE", "No rate is in effect today for this crop at this "
                        + "centre. Someone with rate permission must add one before procurement."));
    }

    private static Map<String, Object> snapshot(Procurement p) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("status", p.status().name());
        values.put("bookingId", p.bookingId());
        values.put("approvedQuantity", p.amounts().quantity().toString());
        values.put("ratePerUnit", p.amounts().ratePerUnit().toString());
        values.put("rateConfigId", p.rateConfigId());
        values.put("gross", p.amounts().gross().toString());
        values.put("deductions", p.amounts().totalDeductions().toString());
        values.put("net", p.amounts().net().toString());
        return values;
    }

    public record Approval(Procurement procurement, Payment payment) {
    }
}
