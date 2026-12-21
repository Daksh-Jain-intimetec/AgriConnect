package com.agriconnect.queue.domain;

import com.agriconnect.shared.domain.ConflictException;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A checked-in booking's place in the day's queue at a centre. The number is unique per centre and day
 * (FR-6.4) and each booking gets at most one entry (FR-6.3); both are also enforced by unique keys.
 */
public record QueueEntry(Long id, long bookingId, long centreId, LocalDate queueDate, int number, QueueStatus status,
                         long checkedInBy, Instant checkedInAt, Instant calledAt, Long calledBy,
                         Instant serviceStartedAt, Instant completedAt, String noShowReason) {

    public static QueueEntry checkIn(long bookingId, long centreId, LocalDate date, int number, long officerId,
                                     Instant now) {
        return new QueueEntry(null, bookingId, centreId, date, number, QueueStatus.WAITING, officerId, now, null,
                null, null, null, null);
    }

    /** Checks the move is allowed and returns the entry with the new status and its timestamp set. */
    public QueueEntry moveTo(QueueStatus target, long actorId, Instant now, String reason) {
        if (!status.canMoveTo(target)) {
            throw new ConflictException("INVALID_QUEUE_TRANSITION",
                    "Token " + number + " is " + label(status) + " and cannot become " + label(target) + ".");
        }
        return switch (target) {
            case CALLED -> new QueueEntry(id, bookingId, centreId, queueDate, number, target, checkedInBy, checkedInAt,
                    now, actorId, serviceStartedAt, completedAt, noShowReason);
            case IN_SERVICE -> new QueueEntry(id, bookingId, centreId, queueDate, number, target, checkedInBy,
                    checkedInAt, calledAt, calledBy, now, completedAt, noShowReason);
            case COMPLETED -> new QueueEntry(id, bookingId, centreId, queueDate, number, target, checkedInBy,
                    checkedInAt, calledAt, calledBy, serviceStartedAt, now, noShowReason);
            case NO_SHOW -> new QueueEntry(id, bookingId, centreId, queueDate, number, target, checkedInBy,
                    checkedInAt, calledAt, calledBy, serviceStartedAt, now, reason);
            case WAITING -> throw new IllegalStateException("Nothing moves back to WAITING");
        };
    }

    private static String label(QueueStatus status) {
        return status.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
    }
}
