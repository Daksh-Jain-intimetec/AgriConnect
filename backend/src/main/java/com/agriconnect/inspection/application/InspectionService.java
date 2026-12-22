package com.agriconnect.inspection.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.booking.application.BookingService;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.inspection.domain.InspectionInput;
import com.agriconnect.inspection.domain.InspectionRepository;
import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.queue.domain.QueueRepository;
import com.agriconnect.queue.domain.QueueStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records the quality inspection of a checked-in booking at the counter (FR-7.1 to FR-7.4). One inspection
 * per booking: re-inspection is off by default (FR-7.5), so a recorded result cannot be replaced.
 */
@Service
public class InspectionService {

    private final BookingRepository bookings;
    private final BookingService bookingService;
    private final QueueRepository queue;
    private final CropRepository crops;
    private final InspectionRepository inspections;
    private final CentreAccessPolicy access;
    private final AuditRecorder audit;
    private final Notifier notifier;
    private final Clock clock;

    public InspectionService(BookingRepository bookings, BookingService bookingService, QueueRepository queue,
                             CropRepository crops, InspectionRepository inspections, CentreAccessPolicy access,
                             AuditRecorder audit, Notifier notifier, Clock clock) {
        this.bookings = bookings;
        this.bookingService = bookingService;
        this.queue = queue;
        this.crops = crops;
        this.inspections = inspections;
        this.access = access;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
    }

    @Transactional
    public Inspection record(AuthenticatedUser user, Long bookingId, InspectionInput input) {
        if (bookingId == null) {
            throw ValidationException.single("bookingId", "Choose a booking.");
        }
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        access.requireView(user, booking.centreId());
        if (booking.status() != BookingStatus.CHECKED_IN) {
            throw new ConflictException("NOT_CHECKED_IN", "Only a checked-in booking can be inspected.");
        }
        QueueEntry entry = queue.findByBooking(bookingId)
                .orElseThrow(() -> new ConflictException("NOT_IN_QUEUE", "This booking has no queue token."));
        if (!entry.status().isAtCounter()) {
            throw new ConflictException("NOT_CALLED", "Call token " + entry.number() + " to the counter before inspecting.");
        }
        List<Inspection> earlier = inspections.findByBooking(bookingId);
        if (!earlier.isEmpty()) {
            throw new ConflictException("ALREADY_INSPECTED", "This booking has already been inspected.");
        }
        Crop crop = crops.findById(booking.cropId()).orElseThrow();
        Inspection saved = inspections.save(Inspection.record(bookingId, 1, crop, input, user.userId(), clock.instant()));
        QueueEntry completed = entry.moveTo(QueueStatus.COMPLETED, user.userId(), clock.instant(), null);
        if (!queue.changeStatus(completed, entry.status())) {
            throw new ConflictException("QUEUE_CHANGED", "Token " + entry.number() + " was just updated by someone else. Reload.");
        }
        Booking inspected = booking.moveTo(BookingStatus.INSPECTED);
        if (!bookings.changeStatus(inspected, BookingStatus.CHECKED_IN, user.userId(), null)) {
            throw new ConflictException("BOOKING_CHANGED", "This booking was changed by someone else. Reload and try again.");
        }
        // Rejected produce cannot be procured (FR-7.6), so the visit ends here.
        if (saved.decision() == InspectionDecision.REJECTED
                && !bookings.changeStatus(inspected.moveTo(BookingStatus.COMPLETED), BookingStatus.INSPECTED,
                user.userId(), saved.remarks())) {
            throw new ConflictException("BOOKING_CHANGED", "This booking was changed by someone else. Reload and try again.");
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("bookingId", bookingId);
        after.put("decision", saved.decision().name());
        after.put("actualQuantity", saved.actualQuantity().toString());
        after.put("acceptedQuantity", saved.acceptedQuantity().toString());
        after.put("grade", saved.grade() == null ? "" : saved.grade());
        audit.record(AuditEntry.of(user.userId(), "INSPECTION_RECORDED", "Inspection", saved.id())
                .withChange(null, after).withReason(saved.remarks()));
        notifier.toFarmer(booking.farmerId(), NotificationCategory.INSPECTION, "Inspection result: "
                        + saved.decision().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '),
                "Booking " + booking.reference() + ": " + saved.acceptedQuantity() + " of " + saved.actualQuantity()
                        + " accepted." + (saved.remarks() == null ? "" : " Remarks: " + saved.remarks()),
                "/farmer/bookings/" + bookingId);
        return saved;
    }

    /** The booking's farmer or the centre's staff may see results (FR-7.7). */
    @Transactional(readOnly = true)
    public List<Inspection> forBooking(AuthenticatedUser user, long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        if (!bookingService.isOwner(user, booking) && !access.permissions(user, booking.centreId()).canView()) {
            throw new NotFoundException("Booking", bookingId);
        }
        return inspections.findByBooking(bookingId);
    }
}
