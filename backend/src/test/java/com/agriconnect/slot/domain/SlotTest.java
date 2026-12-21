package com.agriconnect.slot.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SlotTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);
    private static final TimeWindow MORNING = new TimeWindow(LocalTime.of(9, 0), LocalTime.of(11, 0));

    private static Slot slot(String capacity, String reserved, SlotStatus status) {
        return new Slot(1L, 1, 1, DAY, MORNING.start(), MORNING.end(), Quantity.of(capacity), Quantity.of(reserved), status);
    }

    @Test
    void availabilityIsCapacityMinusReserved() {
        assertEquals(Quantity.of("35"), slot("100", "65", SlotStatus.OPEN).remaining());
    }

    @Test
    void onlyOpenFutureSlotsWithRoomAreBookable() {
        LocalDateTime before = DAY.atTime(8, 0);
        assertTrue(slot("100", "0", SlotStatus.OPEN).isBookable(before));
        assertFalse(slot("100", "100", SlotStatus.OPEN).isBookable(before));
        assertFalse(slot("100", "0", SlotStatus.CLOSED).isBookable(before));
        assertFalse(slot("100", "0", SlotStatus.OPEN).isBookable(DAY.atTime(9, 0)));
    }

    @Test
    void capacityCannotDropBelowWhatIsBooked() {
        var ex = assertThrows(ValidationException.class, () -> slot("100", "60", SlotStatus.OPEN).withCapacity(Quantity.of("50")));
        assertEquals("capacity", ex.fieldErrors().get(0).field());
        assertEquals(Quantity.of("60"), slot("100", "60", SlotStatus.OPEN).withCapacity(Quantity.of("60")).capacity());
    }

    @Test
    void bookedSlotsAreClosedNotRemoved() {
        assertThrows(ConflictException.class, () -> slot("100", "10", SlotStatus.OPEN).remove());
        assertEquals(SlotStatus.INACTIVE, slot("100", "0", SlotStatus.OPEN).remove().status());
        assertEquals(SlotStatus.CLOSED, slot("100", "10", SlotStatus.OPEN).close().status());
    }

    @Test
    void reopeningAStartedSlotIsRefused() {
        assertThrows(ConflictException.class, () -> slot("100", "0", SlotStatus.CLOSED).reopen(DAY.atTime(10, 0)));
        assertEquals(SlotStatus.OPEN, slot("100", "0", SlotStatus.CLOSED).reopen(DAY.atTime(7, 0)).status());
    }

    @Test
    void planExpandsChosenWeekdaysAndWindows() {
        var plan = new SlotPlan(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                List.of(MORNING, new TimeWindow(LocalTime.of(14, 0), LocalTime.of(16, 0))), new BigDecimal("50"));

        var occurrences = plan.expand(LocalDate.of(2026, 12, 9));

        assertEquals(4, occurrences.size());
        assertEquals(LocalDate.of(2026, 12, 14), occurrences.get(0).date());
        assertEquals(LocalDate.of(2026, 12, 16), occurrences.get(3).date());
    }

    @Test
    void planRejectsBadTimesOverlapsAndPastDates() {
        var bad = new SlotPlan(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20), Set.of(DayOfWeek.MONDAY),
                List.of(new TimeWindow(LocalTime.of(11, 0), LocalTime.of(9, 0)), MORNING,
                        new TimeWindow(LocalTime.of(10, 0), LocalTime.of(12, 0))),
                BigDecimal.ZERO);

        var ex = assertThrows(ValidationException.class, () -> bad.expand(LocalDate.of(2026, 12, 9)));

        var fields = ex.fieldErrors().stream().map(e -> e.field()).toList();
        assertTrue(fields.contains("from"));
        assertTrue(fields.contains("windows[0].end"));
        assertTrue(fields.contains("windows[2].start"));
        assertTrue(fields.contains("capacity"));
    }
}
