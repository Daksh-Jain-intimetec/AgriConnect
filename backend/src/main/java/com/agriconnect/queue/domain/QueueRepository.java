package com.agriconnect.queue.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QueueRepository {

    Optional<QueueEntry> findById(long id);

    Optional<QueueEntry> findByBooking(long bookingId);

    List<QueueEntry> findByBookings(Collection<Long> bookingIds);

    /** The day's queue at a centre in token order. */
    List<QueueEntry> forDay(long centreId, LocalDate date);

    /**
     * The lowest-numbered WAITING entry for the day that no other transaction is holding, locked until this
     * transaction ends.
     */
    Optional<QueueEntry> nextWaiting(long centreId, LocalDate date);

    /** The next free token number for the day. The caller must hold the centre's lock so two check-ins don't race. */
    int nextNumber(long centreId, LocalDate date);

    QueueEntry create(QueueEntry entry);

    /**
     * Writes {@code changed} only if the stored entry is still in {@code expected} status. Returns false,
     * changing nothing, if someone else moved it first.
     */
    boolean changeStatus(QueueEntry changed, QueueStatus expected);
}
