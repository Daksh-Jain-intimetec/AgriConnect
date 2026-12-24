package com.agriconnect.booking.application;

import static com.agriconnect.support.OperationsFixture.TODAY;
import static com.agriconnect.support.OperationsFixture.TOMORROW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.OperationsFixture;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BookingServiceTest {

    private final OperationsFixture f = new OperationsFixture();

    private static BigDecimal qty(String value) {
        return new BigDecimal(value);
    }

    @Test
    void farmerBooksAndCapacityIsReserved() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");

        var booking = f.bookingService.book(f.farmer, slot.id(), qty("40"));

        assertEquals(BookingStatus.CONFIRMED, booking.status());
        assertTrue(booking.reference().startsWith("AC-"));
        assertEquals(TOMORROW, booking.slotDate());
        assertEquals(Quantity.of("60"), f.slots.findById(slot.id()).orElseThrow().remaining());
        assertEquals(1, f.bookingQueries.myBookings(f.farmer, null, PageRequest.of(0, 20)).totalItems());
        assertEquals(1, f.bookings.history(booking.id()).size());
        assertTrue(f.audit.actions().contains("BOOKING_CREATED"));
    }

    @Test
    void bookingMoreThanIsLeftIsRefused() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "50");
        f.bookingService.book(f.farmer, slot.id(), qty("30"));

        var ex = assertThrows(ConflictException.class, () -> f.bookingService.book(f.otherFarmer, slot.id(), qty("30")));

        assertEquals("INSUFFICIENT_CAPACITY", ex.code());
        assertEquals(Quantity.of("30"), f.slots.findById(slot.id()).orElseThrow().reserved());
    }

    @Test
    void aFarmerHoldsOneActiveBookingPerSlot() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");
        f.bookingService.book(f.farmer, slot.id(), qty("10"));

        var ex = assertThrows(ConflictException.class, () -> f.bookingService.book(f.farmer, slot.id(), qty("10")));
        assertEquals("ALREADY_BOOKED", ex.code());
    }

    @Test
    void closedStartedAndUnpricedSlotsCannotBeBooked() {
        var closed = f.slot(TOMORROW, "10:00", "12:00", "100");
        f.planning.close(f.manager, f.centreId, closed.id(), null);
        var started = f.slot(TODAY, "08:00", "10:00", "100");

        assertEquals("SLOT_CLOSED", assertThrows(ConflictException.class,
                () -> f.bookingService.book(f.farmer, closed.id(), qty("1"))).code());
        assertEquals("SLOT_STARTED", assertThrows(ConflictException.class,
                () -> f.bookingService.book(f.farmer, started.id(), qty("1"))).code());

        var lastYear = f.slot(TOMORROW, "14:00", "16:00", "100");
        f.rates.clear();
        assertEquals("NO_RATE", assertThrows(ConflictException.class,
                () -> f.bookingService.book(f.farmer, lastYear.id(), qty("1"))).code());
    }

    @Test
    void onlyFarmersBookAndQuantityIsValidated() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");

        assertThrows(ForbiddenException.class, () -> f.bookingService.book(f.officer, slot.id(), qty("1")));
        assertThrows(ValidationException.class, () -> f.bookingService.book(f.farmer, slot.id(), qty("0")));
        assertThrows(ValidationException.class, () -> f.bookingService.book(f.farmer, slot.id(), qty("1.234")));
    }

    @Test
    void farmerCancelsBeforeCutOffAndCapacityReturns() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");
        var booking = f.bookingService.book(f.farmer, slot.id(), qty("40"));

        f.at(TODAY.atTime(22, 0));
        var cancelled = f.bookingService.cancel(f.farmer, booking.id(), null);

        assertEquals(BookingStatus.CANCELLED, cancelled.status());
        assertEquals(Quantity.of("100"), f.slots.findById(slot.id()).orElseThrow().remaining());
        assertEquals(2, f.bookings.history(booking.id()).size());
    }

    @Test
    void farmerCannotCancelAfterCutOffButManagerCanWithReason() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");
        var booking = f.bookingService.book(f.farmer, slot.id(), qty("40"));
        f.at(TODAY.atTime(22, 1));

        assertEquals("CANCELLATION_CLOSED", assertThrows(ConflictException.class,
                () -> f.bookingService.cancel(f.farmer, booking.id(), null)).code());
        assertThrows(ValidationException.class, () -> f.bookingService.cancel(f.manager, booking.id(), " "));
        assertThrows(ForbiddenException.class, () -> f.bookingService.cancel(f.officer, booking.id(), "Rain"));

        f.bookingService.cancel(f.manager, booking.id(), "Yard flooded");
        assertEquals("Yard flooded", f.bookings.history(booking.id()).get(1).reason());
    }

    @Test
    void anotherFarmerCannotSeeOrCancelTheBooking() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");
        var booking = f.bookingService.book(f.farmer, slot.id(), qty("40"));

        assertThrows(NotFoundException.class, () -> f.bookingQueries.details(f.otherFarmer, booking.id()));
        assertThrows(NotFoundException.class, () -> f.bookingService.cancel(f.otherFarmer, booking.id(), "x"));
        assertThrows(NotFoundException.class, () -> f.bookingQueries.details(f.strangerOfficer, booking.id()));
    }

    @Test
    void detailsTellTheFarmerTheDeadlineAndHideStaffNames() {
        var slot = f.slot(TOMORROW, "10:00", "12:00", "100");
        var booking = f.bookingService.book(f.farmer, slot.id(), qty("40"));

        var details = f.bookingQueries.details(f.farmer, booking.id());

        assertTrue(details.actions().canCancel());
        assertEquals(TODAY.atTime(22, 0), details.actions().cancelDeadline());
        assertFalse(details.summary().farmer().isPresent());
        assertTrue(f.bookingQueries.details(f.officer, booking.id()).summary().farmer().isPresent());
    }

    @Test
    void noShowOnlyAfterTheSlotEnds() {
        var slot = f.slot(TODAY, "10:00", "12:00", "100");
        f.at(TODAY.atTime(9, 30));
        var booking = f.bookingService.book(f.farmer, slot.id(), qty("10"));

        assertEquals("SLOT_NOT_OVER", assertThrows(ConflictException.class,
                () -> f.bookingService.markNoShow(f.officer, booking.id(), "Did not come")).code());

        f.at(TODAY.atTime(12, 0));
        assertEquals(BookingStatus.NO_SHOW, f.bookingService.markNoShow(f.officer, booking.id(), "Did not come").status());
        assertNotEquals(0, f.audit.actions().stream().filter("BOOKING_NO_SHOW"::equals).count());
    }

    @Test
    void anUnverifiedFarmerCannotBookYet() {
        var slot = f.slot(TOMORROW, "09:00", "10:00", "100");
        f.farmers.save(f.farmers.findByUserId(f.farmer.userId()).orElseThrow().mobileChanged());

        var mobile = assertThrows(ConflictException.class, () -> f.bookingService.book(f.farmer, slot.id(), qty("5")));
        assertEquals("MOBILE_NOT_VERIFIED", mobile.code());

        f.landVerified = false;
        var land = assertThrows(ConflictException.class,
                () -> f.bookingService.book(f.otherFarmer, slot.id(), qty("5")));
        assertEquals("LAND_NOT_VERIFIED", land.code());
        assertEquals(Quantity.of("100"), f.slots.findById(slot.id()).orElseThrow().remaining());
    }
}
