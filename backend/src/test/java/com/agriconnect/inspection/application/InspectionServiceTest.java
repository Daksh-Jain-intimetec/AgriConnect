package com.agriconnect.inspection.application;

import static com.agriconnect.support.OperationsFixture.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.inspection.domain.InspectionInput;
import com.agriconnect.queue.domain.QueueStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.support.OperationsFixture;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InspectionServiceTest {

    private final OperationsFixture f = new OperationsFixture();
    private Booking booking;
    private long entryId;

    @BeforeEach
    void checkedInBooking() {
        f.at(TODAY.atTime(7, 0));
        booking = f.bookingService.book(f.farmer, f.slot(TODAY, "09:00", "11:00", "100").id(), new BigDecimal("50"));
        f.at(TODAY.atTime(9, 10));
        entryId = f.queueService.checkIn(f.officer, booking.id()).entry().id();
    }

    private static InspectionInput partial() {
        return new InspectionInput(new BigDecimal("48"), new BigDecimal("45"),
                Map.of("moisture", new BigDecimal("13"), "foreignMatter", new BigDecimal("1")), "FAQ",
                InspectionDecision.PARTIALLY_ACCEPTED, "3 bags wet");
    }

    @Test
    void theTokenMustBeCalledFirst() {
        assertEquals("NOT_CALLED", assertThrows(ConflictException.class,
                () -> f.inspectionService.record(f.officer, booking.id(), partial())).code());
    }

    @Test
    void recordingCompletesTheTokenAndBooking() {
        f.queueService.callNext(f.officer, f.centreId);

        var inspection = f.inspectionService.record(f.officer, booking.id(), partial());

        assertEquals(InspectionDecision.PARTIALLY_ACCEPTED, inspection.decision());
        assertEquals(QueueStatus.COMPLETED, f.queue.findById(entryId).orElseThrow().status());
        assertEquals(BookingStatus.INSPECTED, f.bookings.findById(booking.id()).orElseThrow().status());
        assertTrue(f.audit.actions().contains("INSPECTION_RECORDED"));
        assertEquals(1, f.inspectionService.forBooking(f.farmer, booking.id()).size());
        assertThrows(NotFoundException.class, () -> f.inspectionService.forBooking(f.otherFarmer, booking.id()));
        assertTrue(f.bookingQueries.details(f.farmer, booking.id()).summary().inspection().isPresent());
    }

    @Test
    void aBookingIsInspectedOnce() {
        f.queueService.callNext(f.officer, f.centreId);
        f.inspectionService.record(f.officer, booking.id(), partial());

        assertEquals("NOT_CHECKED_IN", assertThrows(ConflictException.class,
                () -> f.inspectionService.record(f.officer, booking.id(), partial())).code());
    }
}
