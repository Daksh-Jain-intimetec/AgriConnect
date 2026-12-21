package com.agriconnect.booking.application;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingReference;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingSearch;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.booking.domain.BookingStatusChange;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.CentrePermissions;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.queue.domain.QueueRepository;
import com.agriconnect.queue.domain.QueueStatus;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.slot.domain.Slot;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Booking reads for farmers (FR-5.4, FR-6.8, FR-7.7) and centre staff (FR-5.8, FR-6.1). */
@Service
public class BookingQueryService {

    private final BookingRepository bookings;
    private final FarmerProfileRepository farmers;
    private final UserRepository users;
    private final QueueRepository queue;
    private final BookingAssembler assembler;
    private final CentreAccessPolicy access;
    private final BookingPolicySettings settings;
    private final Clock clock;

    public BookingQueryService(BookingRepository bookings, FarmerProfileRepository farmers, UserRepository users,
                               QueueRepository queue, BookingAssembler assembler, CentreAccessPolicy access,
                               BookingPolicySettings settings, Clock clock) {
        this.bookings = bookings;
        this.farmers = farmers;
        this.users = users;
        this.queue = queue;
        this.assembler = assembler;
        this.access = access;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<BookingSummary> myBookings(AuthenticatedUser user, BookingStatus status, PageRequest pageRequest) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("Only farmers have bookings.");
        }
        return farmers.findByUserId(user.userId())
                .map(profile -> {
                    Page<Booking> page = bookings.findByFarmer(profile.id(), status, pageRequest);
                    return new Page<>(assembler.many(page.items(), false), page.page(), page.size(), page.totalItems());
                })
                .orElseGet(() -> new Page<>(List.of(), pageRequest.page(), pageRequest.size(), 0));
    }

    /** The farmer who owns the booking, or staff of its centre, may see it. Anyone else gets 404. */
    @Transactional(readOnly = true)
    public BookingDetails details(AuthenticatedUser user, long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        return describe(user, booking);
    }

    /** Officer lookup by typed or scanned reference, limited to the officer's own centres (FR-6.1). */
    @Transactional(readOnly = true)
    public BookingDetails byReference(AuthenticatedUser user, String reference) {
        String normalised = BookingReference.normalise(reference);
        if (normalised == null) {
            throw ValidationException.single("reference", "Enter a booking reference like AC-7KQ2M9XD.");
        }
        Booking booking = bookings.findByReference(normalised)
                .orElseThrow(() -> new NotFoundException("Booking", normalised));
        if (!access.permissions(user, booking.centreId()).canView()) {
            throw new NotFoundException("Booking", normalised);
        }
        return describe(user, booking);
    }

    @Transactional(readOnly = true)
    public Page<BookingSummary> centreBookings(AuthenticatedUser user, BookingSearch search, PageRequest pageRequest) {
        access.requireView(user, search.centreId());
        Page<Booking> page = bookings.search(search, pageRequest);
        return new Page<>(assembler.many(page.items(), true), page.page(), page.size(), page.totalItems());
    }

    /** Today's numbers for the officer dashboard. */
    @Transactional(readOnly = true)
    public DaySummary daySummary(AuthenticatedUser user, long centreId, LocalDate date) {
        access.requireView(user, centreId);
        LocalDate day = date == null ? LocalDate.now(clock) : date;
        Map<BookingStatus, Long> counts = bookings.countByStatus(centreId, day);
        Map<QueueStatus, Long> queueCounts = new EnumMap<>(QueueStatus.class);
        for (QueueStatus status : QueueStatus.values()) {
            queueCounts.put(status, 0L);
        }
        queue.forDay(centreId, day).forEach(entry -> queueCounts.merge(entry.status(), 1L, Long::sum));
        return new DaySummary(day, counts, queueCounts);
    }

    private BookingDetails describe(AuthenticatedUser user, Booking booking) {
        boolean owner = user.hasRole(Role.FARMER) && farmers.findByUserId(user.userId())
                .map(p -> p.id() == booking.farmerId()).orElse(false);
        CentrePermissions permissions = access.permissions(user, booking.centreId());
        if (!owner && !permissions.canView()) {
            throw new NotFoundException("Booking", booking.id());
        }
        BookingSummary summary = assembler.one(booking, !owner);
        List<BookingStatusChange> history = bookings.history(booking.id());
        Map<Long, String> names = users.findByIds(history.stream().map(BookingStatusChange::actorId)
                        .collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(UserAccount::id, UserAccount::fullName));
        List<HistoryItem> items = history.stream()
                .map(h -> new HistoryItem(h, owner && h.actorId() != user.userId() ? "Centre staff"
                        : names.getOrDefault(h.actorId(), "Unknown")))
                .toList();
        return new BookingDetails(summary, items, actions(booking, summary.slot(), summary, owner, permissions));
    }

    private Actions actions(Booking booking, Slot slot, BookingSummary summary, boolean owner,
                            CentrePermissions permissions) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        boolean confirmed = booking.status() == BookingStatus.CONFIRMED;
        var policy = settings.cancellationPolicy();
        LocalDateTime deadline = policy.farmerDeadline(slot.startsAt());
        boolean farmerCancel = owner && confirmed && policy.farmerMayCancel(slot.startsAt(), now);
        boolean staffCancel = !owner && confirmed && permissions.canManage();
        boolean staff = !owner && permissions.canView();
        QueueStatus queueStatus = summary.queue().map(QueueEntry::status).orElse(null);
        boolean slotOver = !now.isBefore(slot.date().atTime(slot.endTime()));
        return new Actions(
                farmerCancel || staffCancel,
                owner && confirmed ? deadline : null,
                staff && confirmed && booking.slotDate().equals(today),
                staff && confirmed && slotOver,
                staff && booking.status() == BookingStatus.CHECKED_IN && queueStatus != null && queueStatus.isAtCounter());
    }

    public record BookingDetails(BookingSummary summary, List<HistoryItem> history, Actions actions) {
    }

    public record HistoryItem(BookingStatusChange change, String actorName) {
    }

    /** What the viewer may do next, so screens show only buttons that will work. */
    public record Actions(boolean canCancel, LocalDateTime cancelDeadline, boolean canCheckIn, boolean canMarkNoShow,
                          boolean canInspect) {
    }

    public record DaySummary(LocalDate date, Map<BookingStatus, Long> bookings, Map<QueueStatus, Long> queue) {
    }
}
