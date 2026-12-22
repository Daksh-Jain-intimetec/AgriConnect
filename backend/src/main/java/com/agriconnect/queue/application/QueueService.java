package com.agriconnect.queue.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.booking.application.BookingAssembler;
import com.agriconnect.booking.application.BookingSummary;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.queue.domain.QueueRepository;
import com.agriconnect.queue.domain.QueueStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Check-in and the day's queue at a centre (FR-6.1 to FR-6.7). */
@Service
public class QueueService {

    static final int MAX_REASON = 300;
    private static final int CALL_ATTEMPTS = 3;

    private final BookingRepository bookings;
    private final QueueRepository queue;
    private final CentreRepository centres;
    private final CentreAccessPolicy access;
    private final BookingAssembler assembler;
    private final AuditRecorder audit;
    private final Notifier notifier;
    private final Clock clock;

    public QueueService(BookingRepository bookings, QueueRepository queue, CentreRepository centres,
                        CentreAccessPolicy access, BookingAssembler assembler, AuditRecorder audit, Notifier notifier,
                        Clock clock) {
        this.bookings = bookings;
        this.queue = queue;
        this.centres = centres;
        this.access = access;
        this.assembler = assembler;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
    }

    /**
     * Verifies the booking is for today, at a centre the officer works at, and still confirmed (FR-6.2), then
     * issues the next token. The centre row is locked while numbering so two officers never hand out the same
     * number; the unique keys on queue_entries back this up (FR-6.3, FR-6.4).
     */
    @Transactional
    public QueueRow checkIn(AuthenticatedUser user, long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        Centre centre = access.requireView(user, booking.centreId());
        LocalDate today = LocalDate.now(clock);
        if (booking.status() == BookingStatus.CHECKED_IN) {
            throw new ConflictException("ALREADY_CHECKED_IN", "This booking is already checked in.");
        }
        Booking checkedIn = booking.moveTo(BookingStatus.CHECKED_IN);
        if (!booking.slotDate().equals(today)) {
            throw new ConflictException("WRONG_DAY", "This booking is for " + booking.slotDate()
                    + ", not today. It can only be checked in on its slot date.");
        }
        if (!centre.active()) {
            throw new ConflictException("CENTRE_INACTIVE", "This centre is inactive.");
        }
        // Check-ins at one centre run one at a time. Take the centre lock before writing anything: writing the
        // booking first takes a shared lock on the centre row, and two such shared locks deadlock on upgrade.
        centres.lockById(centre.id());
        // The conditional update claims the booking, so a second officer checking in the same farmer stops here.
        if (!bookings.changeStatus(checkedIn, BookingStatus.CONFIRMED, user.userId(), null)) {
            throw new ConflictException("ALREADY_CHECKED_IN",
                    "This booking was just checked in or changed by someone else. Reload to see it.");
        }
        int number = queue.nextNumber(centre.id(), today);
        QueueEntry entry = queue.create(QueueEntry.checkIn(bookingId, centre.id(), today, number, user.userId(), now()));
        audit.record(AuditEntry.of(user.userId(), "BOOKING_CHECKED_IN", "Booking", bookingId)
                .withChange(Map.of("status", booking.status().name()),
                        Map.of("status", checkedIn.status().name(), "queueNumber", number, "queueDate", today.toString())));
        notifier.toFarmer(booking.farmerId(), NotificationCategory.QUEUE, "Checked in: token " + number,
                "You are checked in at " + centre.name() + " for booking " + booking.reference() + ". Your token is "
                        + number + ". Wait to be called.", "/farmer/bookings/" + bookingId);
        return row(entry, checkedIn);
    }

    @Transactional(readOnly = true)
    public List<QueueRow> forDay(AuthenticatedUser user, long centreId, LocalDate date) {
        access.requireView(user, centreId);
        LocalDate day = date == null ? LocalDate.now(clock) : date;
        List<QueueEntry> entries = queue.forDay(centreId, day);
        if (entries.isEmpty()) {
            return List.of();
        }
        List<Booking> booked = bookings.findByIds(entries.stream().map(QueueEntry::bookingId).toList());
        Map<Long, BookingSummary> summaries = assembler.many(booked, true).stream()
                .collect(Collectors.toMap(s -> s.booking().id(), Function.identity()));
        return entries.stream().map(e -> new QueueRow(e, summaries.get(e.bookingId()))).toList();
    }

    /** Calls the lowest-numbered waiting token for today (FR-6.6). Retries if another officer got there first. */
    @Transactional
    public QueueRow callNext(AuthenticatedUser user, long centreId) {
        access.requireView(user, centreId);
        LocalDate today = LocalDate.now(clock);
        for (int attempt = 0; attempt < CALL_ATTEMPTS; attempt++) {
            QueueEntry next = queue.nextWaiting(centreId, today)
                    .orElseThrow(() -> new ConflictException("QUEUE_EMPTY", "No one is waiting."));
            QueueEntry called = next.moveTo(QueueStatus.CALLED, user.userId(), now(), null);
            if (queue.changeStatus(called, QueueStatus.WAITING)) {
                recordQueueAction(user, called, "QUEUE_CALLED", QueueStatus.WAITING, null);
                QueueRow row = row(called);
                notifyCalled(row);
                return row;
            }
        }
        throw new ConflictException("QUEUE_BUSY", "Other officers are calling at the same time. Try again.");
    }

    /** Calls one specific waiting token, for example a farmer with a medical need. */
    @Transactional
    public QueueRow call(AuthenticatedUser user, long entryId) {
        QueueRow row = move(user, entryId, QueueStatus.CALLED, "QUEUE_CALLED", null, true);
        notifyCalled(row);
        return row;
    }

    private void notifyCalled(QueueRow row) {
        Booking booking = row.summary().booking();
        notifier.toFarmer(booking.farmerId(), NotificationCategory.QUEUE, "Token " + row.entry().number() + " called",
                "Please come to the counter at " + row.summary().centre().name() + " now.",
                "/farmer/bookings/" + booking.id());
    }

    @Transactional
    public QueueRow startService(AuthenticatedUser user, long entryId) {
        return move(user, entryId, QueueStatus.IN_SERVICE, "QUEUE_SERVICE_STARTED", null, true);
    }

    /** FR-6.7. Both the token and the booking become NO_SHOW. */
    @Transactional
    public QueueRow markNoShow(AuthenticatedUser user, long entryId, String reason) {
        String why = reason == null || reason.isBlank() ? null : reason.trim();
        if (why == null) {
            throw ValidationException.single("reason", "Give a reason.");
        }
        if (why.length() > MAX_REASON) {
            throw ValidationException.single("reason", "Reason must be at most " + MAX_REASON + " characters.");
        }
        QueueRow row = move(user, entryId, QueueStatus.NO_SHOW, "QUEUE_NO_SHOW", why, false);
        Booking booking = row.summary().booking();
        Booking noShow = booking.moveTo(BookingStatus.NO_SHOW);
        if (!bookings.changeStatus(noShow, booking.status(), user.userId(), why)) {
            throw new ConflictException("BOOKING_CHANGED", "This booking was changed by someone else. Reload and try again.");
        }
        return row(row.entry(), noShow);
    }

    private QueueRow move(AuthenticatedUser user, long entryId, QueueStatus target, String action, String reason,
                          boolean todayOnly) {
        QueueEntry entry = queue.findById(entryId).orElseThrow(() -> new NotFoundException("Queue entry", entryId));
        access.requireView(user, entry.centreId());
        if (todayOnly && !entry.queueDate().equals(LocalDate.now(clock))) {
            throw new ConflictException("NOT_TODAY", "This token is from " + entry.queueDate() + ".");
        }
        QueueEntry changed = entry.moveTo(target, user.userId(), now(), reason);
        if (!queue.changeStatus(changed, entry.status())) {
            throw new ConflictException("QUEUE_CHANGED", "Token " + entry.number() + " was just updated by someone else. Reload.");
        }
        recordQueueAction(user, changed, action, entry.status(), reason);
        return row(changed);
    }

    private void recordQueueAction(AuthenticatedUser user, QueueEntry entry, String action, QueueStatus from,
                                   String reason) {
        audit.record(AuditEntry.of(user.userId(), action, "QueueEntry", entry.id())
                .withChange(Map.of("status", from.name()), Map.of("status", entry.status().name(),
                        "bookingId", entry.bookingId(), "queueNumber", entry.number()))
                .withReason(reason));
    }

    private QueueRow row(QueueEntry entry) {
        return row(entry, bookings.findById(entry.bookingId()).orElseThrow());
    }

    private QueueRow row(QueueEntry entry, Booking booking) {
        BookingSummary summary = assembler.one(booking, true);
        return new QueueRow(entry, new BookingSummary(summary.booking(), summary.centre(), summary.crop(),
                summary.slot(), summary.farmer(), java.util.Optional.of(entry), summary.inspection()));
    }

    private Instant now() {
        return clock.instant();
    }

    public record QueueRow(QueueEntry entry, BookingSummary summary) {
    }
}
