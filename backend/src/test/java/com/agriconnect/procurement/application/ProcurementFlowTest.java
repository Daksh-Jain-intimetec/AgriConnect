package com.agriconnect.procurement.application;

import static com.agriconnect.support.OperationsFixture.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateTerms;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.inspection.domain.InspectionInput;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.payment.domain.PaymentStatus;
import com.agriconnect.procurement.domain.ProcurementStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.OperationsFixture;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Inspection to procurement to payment, through the real services and in-memory repositories. */
class ProcurementFlowTest {

    private final OperationsFixture f = new OperationsFixture();
    private Booking booking;

    @BeforeEach
    void inspectedBooking() {
        booking = inspected(InspectionDecision.PARTIALLY_ACCEPTED, "45");
    }

    private Booking inspected(InspectionDecision decision, String accepted) {
        f.at(TODAY.atTime(7, 0));
        Booking b = f.bookingService.book(f.farmer, f.slot(TODAY, "09:00", "11:00", "100").id(), new BigDecimal("50"));
        f.at(TODAY.atTime(9, 10));
        f.queueService.checkIn(f.officer, b.id());
        f.queueService.callNext(f.officer, f.centreId);
        f.inspectionService.record(f.officer, b.id(), new InspectionInput(new BigDecimal("48"),
                new BigDecimal(accepted), Map.of("moisture", new BigDecimal("13"), "foreignMatter", BigDecimal.ONE),
                "FAQ", decision, decision == InspectionDecision.REJECTED ? "Too wet" : "3 bags wet"));
        return b;
    }

    private void grantPayments() {
        var a = f.assignments.find(f.manager.userId(), f.centreId).orElseThrow();
        f.assignments.save(a.withPaymentPermission(true), f.admin.userId());
    }

    @Test
    void officerPreparesAtTodaysRateAndManagersAreTold() {
        var p = f.procurementService.prepare(f.officer, booking.id(), null, null);
        assertEquals(ProcurementStatus.PENDING_APPROVAL, p.status());
        assertEquals(Money.of("102375.00"), p.amounts().net());
        assertEquals(1, f.notifier.of(NotificationCategory.PROCUREMENT).size());
        assertEquals("managers", f.notifier.of(NotificationCategory.PROCUREMENT).get(0).audience());
    }

    @Test
    void onlyOneProcurementPerBooking() {
        f.procurementService.prepare(f.officer, booking.id(), null, null);
        var ex = assertThrows(ConflictException.class,
                () -> f.procurementService.prepare(f.officer, booking.id(), null, null));
        assertEquals("PROCUREMENT_EXISTS", ex.code());
    }

    @Test
    void approvedQuantityCannotExceedAcceptedAndLoweringNeedsAReason() {
        assertThrows(ValidationException.class,
                () -> f.procurementService.prepare(f.officer, booking.id(), new BigDecimal("46"), null));
        assertThrows(ValidationException.class,
                () -> f.procurementService.prepare(f.officer, booking.id(), new BigDecimal("40"), " "));
        var p = f.procurementService.prepare(f.officer, booking.id(), new BigDecimal("40"), "5 bags not weighed");
        assertEquals(Money.of("91000.00"), p.amounts().net());
    }

    @Test
    void officersCannotApproveAndStrangersCannotSeeIt() {
        var p = f.procurementService.prepare(f.officer, booking.id(), null, null);
        assertThrows(ForbiddenException.class, () -> f.procurementService.approve(f.officer, p.id(), null, null));
        assertThrows(NotFoundException.class,
                () -> f.procurementService.approve(f.strangerOfficer, p.id(), null, null));
    }

    @Test
    void approvalUsesTheRateInEffectOnTheApprovalDayAndOpensAPayment() {
        var p = f.procurementService.prepare(f.officer, booking.id(), null, null);
        f.rates.save(RateConfig.propose(f.centreId, f.wheatId,
                new RateTerms(new BigDecimal("2300"), List.of(), TODAY.plusDays(1), null, 1), TODAY), f.admin.userId());
        f.at(TODAY.plusDays(1).atTime(10, 0));
        var approval = f.procurementService.approve(f.manager, p.id(), null, null);
        assertEquals(Money.of("103500.00"), approval.procurement().amounts().net());
        assertEquals(PaymentStatus.PENDING, approval.payment().status());
        assertEquals(Money.of("103500.00"), approval.payment().amount());
        assertEquals(BookingStatus.COMPLETED, f.bookings.findById(booking.id()).orElseThrow().status());
        assertTrue(f.audit.actions().containsAll(List.of("PROCUREMENT_PREPARED", "PAYMENT_OPENED",
                "PROCUREMENT_APPROVED")));
        var ex = assertThrows(ConflictException.class, () -> f.procurementService.approve(f.manager, p.id(), null, null));
        assertEquals("PROCUREMENT_DECIDED", ex.code());
    }

    @Test
    void declineCompletesTheBookingWithoutPayment() {
        var p = f.procurementService.prepare(f.officer, booking.id(), null, null);
        assertThrows(ValidationException.class, () -> f.procurementService.decline(f.manager, p.id(), ""));
        f.procurementService.decline(f.manager, p.id(), "Budget for the week is used up");
        assertEquals(BookingStatus.COMPLETED, f.bookings.findById(booking.id()).orElseThrow().status());
        assertTrue(f.payments.findByProcurement(p.id()).isEmpty());
    }

    @Test
    void rejectedProduceCannotBeProcured() {
        Booking rejected = inspected(InspectionDecision.REJECTED, "0");
        assertEquals(BookingStatus.COMPLETED, f.bookings.findById(rejected.id()).orElseThrow().status());
        assertThrows(ConflictException.class, () -> f.procurementService.prepare(f.officer, rejected.id(), null, null));
    }

    @Test
    void paymentUpdatesNeedThePermissionAndAreIdempotent() {
        var p = f.procurementService.prepare(f.officer, booking.id(), null, null);
        long paymentId = f.procurementService.approve(f.manager, p.id(), null, null).payment().id();
        assertThrows(ForbiddenException.class, () -> f.paymentService.changeStatus(f.manager, paymentId,
                PaymentStatus.PROCESSING, "key-00000001", null));
        grantPayments();
        var processing = f.paymentService.changeStatus(f.manager, paymentId, PaymentStatus.PROCESSING, "key-00000001",
                null);
        assertEquals(1, processing.attempts());
        // The same request sent again changes nothing.
        var replay = f.paymentService.changeStatus(f.manager, paymentId, PaymentStatus.PROCESSING, "key-00000001",
                null);
        assertEquals(1, replay.attempts());
        assertEquals(2, f.payments.history(paymentId).size());
        var reused = assertThrows(ConflictException.class, () -> f.paymentService.changeStatus(f.manager, paymentId,
                PaymentStatus.COMPLETED, "key-00000001", null));
        assertEquals("IDEMPOTENCY_KEY_REUSED", reused.code());
        assertThrows(ValidationException.class, () -> f.paymentService.changeStatus(f.manager, paymentId,
                PaymentStatus.FAILED, "key-00000002", null));
        var done = f.paymentService.changeStatus(f.manager, paymentId, PaymentStatus.COMPLETED, "key-00000003", null);
        assertNotNull(done.transactionRef());
        assertTrue(done.transactionRef().startsWith("SIM-"));
        assertEquals(PaymentStatus.COMPLETED, f.paymentService.details(f.farmer, paymentId).payment().status());
        assertThrows(NotFoundException.class, () -> f.paymentService.details(f.otherFarmer, paymentId));
    }

    @Test
    void adminsCanAlwaysUpdatePayments() {
        var p = f.procurementService.prepare(f.officer, booking.id(), null, null);
        long paymentId = f.procurementService.approve(f.admin, p.id(), null, null).payment().id();
        assertEquals(PaymentStatus.ON_HOLD, f.paymentService.changeStatus(f.admin, paymentId, PaymentStatus.ON_HOLD,
                "hold-0001", "Bank details being checked").status());
    }

}
