package com.agriconnect.slot.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.ValidationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * A bookable time window for one crop at one centre, with a quantity capacity. Reserved quantity only changes
 * through the repository's atomic reserve and release operations, never through this object.
 */
public record Slot(Long id, long centreId, long cropId, LocalDate date, LocalTime startTime, LocalTime endTime,
                   Quantity capacity, Quantity reserved, SlotStatus status) {

    public static Slot open(long centreId, long cropId, LocalDate date, TimeWindow window, Quantity capacity) {
        if (capacity.isZero()) {
            throw ValidationException.single("capacity", "Capacity must be greater than zero.");
        }
        return new Slot(null, centreId, cropId, date, window.start(), window.end(), capacity, Quantity.ZERO,
                SlotStatus.OPEN);
    }

    public Quantity remaining() {
        return capacity.isGreaterThan(reserved) ? capacity.minus(reserved) : Quantity.ZERO;
    }

    public LocalDateTime startsAt() {
        return date.atTime(startTime);
    }

    public boolean hasStarted(LocalDateTime now) {
        return !now.isBefore(startsAt());
    }

    /** True when a farmer could book this slot now (FR-4.3): open, not started and with capacity left. */
    public boolean isBookable(LocalDateTime now) {
        return status == SlotStatus.OPEN && !hasStarted(now) && !remaining().isZero();
    }

    public Slot withCapacity(Quantity newCapacity) {
        requireNotRemoved();
        if (newCapacity.isZero()) {
            throw ValidationException.single("capacity", "Capacity must be greater than zero.");
        }
        if (reserved.isGreaterThan(newCapacity)) {
            throw ValidationException.single("capacity",
                    "Capacity cannot go below the " + reserved + " already booked.");
        }
        return new Slot(id, centreId, cropId, date, startTime, endTime, newCapacity, reserved, status);
    }

    public Slot close() {
        if (status != SlotStatus.OPEN) {
            throw new ConflictException("SLOT_NOT_OPEN", "Only an open slot can be closed.");
        }
        return withStatus(SlotStatus.CLOSED);
    }

    public Slot reopen(LocalDateTime now) {
        if (status != SlotStatus.CLOSED) {
            throw new ConflictException("SLOT_NOT_CLOSED", "Only a closed slot can be reopened.");
        }
        if (hasStarted(now)) {
            throw new ConflictException("SLOT_STARTED", "This slot has already started.");
        }
        return withStatus(SlotStatus.OPEN);
    }

    /** Withdraws a slot nobody has booked. Booked slots must be closed instead so the bookings stay valid. */
    public Slot remove() {
        requireNotRemoved();
        if (!reserved.isZero()) {
            throw new ConflictException("SLOT_HAS_BOOKINGS",
                    "This slot has bookings. Close it to stop new bookings instead.");
        }
        return withStatus(SlotStatus.INACTIVE);
    }

    private void requireNotRemoved() {
        if (status == SlotStatus.INACTIVE) {
            throw new ConflictException("SLOT_REMOVED", "This slot was removed.");
        }
    }

    private Slot withStatus(SlotStatus newStatus) {
        return new Slot(id, centreId, cropId, date, startTime, endTime, capacity, reserved, newStatus);
    }
}
