package com.agriconnect.slot.domain;

import com.agriconnect.shared.domain.Quantity;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Slots are inserted once; afterwards every change is a conditional, atomic update that re-checks its rule in
 * the database. This is what keeps capacity correct when many farmers book at the same moment (FR-4.6).
 */
public interface SlotRepository {

    Optional<Slot> findById(long id);

    List<Slot> findByIds(Collection<Long> ids);

    /** Slots at a centre between two dates (inclusive), optionally for one crop, ordered by date and time. */
    List<Slot> findForCentre(long centreId, Long cropId, LocalDate from, LocalDate to);

    /** OPEN slots for a crop at any of the given centres between two dates. */
    List<Slot> findOpen(Collection<Long> centreIds, long cropId, LocalDate from, LocalDate to);

    boolean existsWindow(long centreId, long cropId, LocalDate date, LocalTime start);

    Slot create(Slot slot, long createdBy);

    /** Adds to reserved quantity only if the slot is OPEN and stays within capacity. False changes nothing. */
    boolean reserve(long slotId, Quantity quantity);

    /** Gives reserved quantity back (FR-4.7). */
    void release(long slotId, Quantity quantity);

    /** Changes capacity only if the slot is not removed and capacity stays at or above reserved quantity. */
    boolean changeCapacity(long slotId, Quantity capacity);

    /** Moves the slot from one status to another; removal also requires nothing reserved. */
    boolean changeStatus(long slotId, SlotStatus from, SlotStatus to);
}
