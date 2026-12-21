package com.agriconnect.queue.application;

import static com.agriconnect.support.OperationsFixture.TODAY;
import static com.agriconnect.support.OperationsFixture.TOMORROW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.queue.domain.QueueStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.OperationsFixture;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QueueServiceTest {

    private final OperationsFixture f = new OperationsFixture();
    private Booking first;
    private Booking second;

    @BeforeEach
    void bookTwoFarmersToday() {
        f.at(TODAY.atTime(7, 0));
        var slot = f.slot(TODAY, "09:00", "11:00", "100");
        first = f.bookingService.book(f.farmer, slot.id(), BigDecimal.TEN);
        second = f.bookingService.book(f.otherFarmer, slot.id(), BigDecimal.TEN);
        f.at(TODAY.atTime(9, 15));
    }

    @Test
    void checkInIssuesSequentialTokensOncePerBooking() {
        var a = f.queueService.checkIn(f.officer, first.id());
        var b = f.queueService.checkIn(f.officer, second.id());

        assertEquals(1, a.entry().number());
        assertEquals(2, b.entry().number());
        assertEquals(BookingStatus.CHECKED_IN, f.bookings.findById(first.id()).orElseThrow().status());
        assertEquals("ALREADY_CHECKED_IN", assertThrows(ConflictException.class,
                () -> f.queueService.checkIn(f.officer, first.id())).code());
    }

    @Test
    void checkInVerifiesDateCentreAndStatus() {
        f.at(TODAY.atTime(7, 0));
        var later = f.bookingService.book(f.farmer, f.slot(TOMORROW, "09:00", "11:00", "100").id(), BigDecimal.ONE);
        f.at(TODAY.atTime(9, 15));

        assertEquals("WRONG_DAY", assertThrows(ConflictException.class,
                () -> f.queueService.checkIn(f.officer, later.id())).code());
        assertThrows(ForbiddenException.class, () -> f.queueService.checkIn(f.strangerOfficer, first.id()));

        f.bookingService.cancel(f.manager, second.id(), "Duplicate");
        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(ConflictException.class,
                () -> f.queueService.checkIn(f.officer, second.id())).code());
    }

    @Test
    void callNextTakesTheLowestWaitingToken() {
        f.queueService.checkIn(f.officer, first.id());
        f.queueService.checkIn(f.officer, second.id());

        assertEquals(1, f.queueService.callNext(f.officer, f.centreId).entry().number());
        assertEquals(2, f.queueService.callNext(f.officer, f.centreId).entry().number());
        assertEquals("QUEUE_EMPTY", assertThrows(ConflictException.class,
                () -> f.queueService.callNext(f.officer, f.centreId)).code());
        assertEquals(f.officer.userId(), f.queue.findByBooking(first.id()).orElseThrow().calledBy());
    }

    @Test
    void noShowNeedsAReasonAndClosesTheBooking() {
        var row = f.queueService.checkIn(f.officer, first.id());

        assertThrows(ValidationException.class, () -> f.queueService.markNoShow(f.officer, row.entry().id(), ""));
        var result = f.queueService.markNoShow(f.officer, row.entry().id(), "Left before being called");

        assertEquals(QueueStatus.NO_SHOW, result.entry().status());
        assertEquals(BookingStatus.NO_SHOW, f.bookings.findById(first.id()).orElseThrow().status());
    }

    @Test
    void aTokenInServiceCannotBeANoShow() {
        var row = f.queueService.checkIn(f.officer, first.id());
        f.queueService.callNext(f.officer, f.centreId);
        f.queueService.startService(f.officer, row.entry().id());

        assertThrows(ConflictException.class, () -> f.queueService.markNoShow(f.officer, row.entry().id(), "Gone"));
    }

    @Test
    void daySummaryCountsBookingsAndTokens() {
        f.queueService.checkIn(f.officer, first.id());

        var summary = f.bookingQueries.daySummary(f.officer, f.centreId, null);

        assertEquals(1L, summary.bookings().get(BookingStatus.CONFIRMED));
        assertEquals(1L, summary.bookings().get(BookingStatus.CHECKED_IN));
        assertEquals(1L, summary.queue().get(QueueStatus.WAITING));
    }
}
