package com.agriconnect.booking.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingReference;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.booking.domain.CancellationPolicy;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.centre.domain.RateConfigRepository;
import com.agriconnect.centre.domain.RateSchedule;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.domain.BookingEligibility;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.booking.domain.ReadinessLink;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotRepository;
import com.agriconnect.slot.domain.SlotStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Booking, cancellation and no-show for bookings that never arrived (FR-4.5 to FR-4.7, FR-5.1 to FR-5.7). */
@Service
public class BookingService {

    static final int MAX_REASON = 300;
    private static final int REFERENCE_ATTEMPTS = 5;

    private final FarmerProfileRepository farmers;
    private final SlotRepository slots;
    private final CentreRepository centres;
    private final CropRepository crops;
    private final CentreCropRepository centreCrops;
    private final RateConfigRepository rates;
    private final BookingRepository bookings;
    private final CentreAccessPolicy access;
    private final BookingPolicySettings settings;
    private final AuditRecorder audit;
    private final Notifier notifier;
    private final ReadinessLink readiness;
    private final BookingEligibility eligibility;
    private final Clock clock;
    private final RandomGenerator random;

    public BookingService(FarmerProfileRepository farmers, SlotRepository slots, CentreRepository centres,
                          CropRepository crops, CentreCropRepository centreCrops, RateConfigRepository rates,
                          BookingRepository bookings, CentreAccessPolicy access, BookingPolicySettings settings,
                          AuditRecorder audit, Notifier notifier, ReadinessLink readiness,
                          BookingEligibility eligibility, Clock clock, RandomGenerator random) {
        this.farmers = farmers;
        this.slots = slots;
        this.centres = centres;
        this.crops = crops;
        this.centreCrops = centreCrops;
        this.rates = rates;
        this.bookings = bookings;
        this.access = access;
        this.settings = settings;
        this.audit = audit;
        this.notifier = notifier;
        this.readiness = readiness;
        this.eligibility = eligibility;
        this.clock = clock;
        this.random = random;
    }

    /**
     * Books quantity in a slot for the signed-in farmer. The farmer's profile row is locked first so their own
     * parallel requests run one at a time, and the reservation is a single conditional UPDATE so no two farmers
     * can take the same remaining capacity (FR-4.6).
     */
    @Transactional
    public Booking book(AuthenticatedUser user, Long slotId, BigDecimal quantity) {
        return book(user, slotId, quantity, null);
    }

    /** As {@link #book(AuthenticatedUser, Long, BigDecimal)}, linking the readiness check it was made from. */
    @Transactional
    public Booking book(AuthenticatedUser user, Long slotId, BigDecimal quantity, Long assessmentId) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("Only farmers can book slots.");
        }
        new com.agriconnect.shared.domain.Validator()
                .required("slotId", slotId, "Slot")
                .required("quantity", quantity, "Quantity")
                .positive("quantity", quantity, "Quantity")
                .check(quantity == null || quantity.scale() <= Quantity.SCALE, "quantity", "Use at most two decimal places.")
                .throwIfInvalid();
        // This lock must be the transaction's first read: InnoDB then takes its read snapshot after the lock is
        // held, so the duplicate check below sees bookings committed by the farmer's other requests.
        FarmerProfile farmer = farmers.lockByUserId(user.userId())
                .orElseThrow(() -> new ForbiddenException("Complete your farmer registration before booking."));
        eligibility.requireCanBook(farmer);
        Slot slot = slots.findById(slotId).orElseThrow(() -> new NotFoundException("Slot", slotId));
        requireBookable(slot);
        Quantity wanted = Quantity.of(quantity);
        if (wanted.isGreaterThan(slot.remaining())) {
            throw new ConflictException("INSUFFICIENT_CAPACITY", "Only " + slot.remaining() + " is left in this slot.");
        }
        if (bookings.hasActiveBooking(farmer.id(), slot.id())) {
            throw new ConflictException("ALREADY_BOOKED", "You already have a booking in this slot.");
        }
        if (!slots.reserve(slot.id(), wanted)) {
            Slot latest = slots.findById(slot.id()).orElseThrow();
            if (latest.status() != SlotStatus.OPEN) {
                throw new ConflictException("SLOT_CLOSED", "This slot was just closed to new bookings.");
            }
            throw new ConflictException("INSUFFICIENT_CAPACITY",
                    "Someone else booked first. Only " + latest.remaining() + " is left in this slot.");
        }
        Booking saved = bookings.create(Booking.confirm(newReference(), farmer.id(), slot.id(), slot.centreId(),
                slot.cropId(), slot.date(), wanted), user.userId());
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("reference", saved.reference());
        after.put("slotId", slot.id());
        after.put("centreId", slot.centreId());
        after.put("cropId", slot.cropId());
        after.put("quantity", wanted.toString());
        if (assessmentId != null) {
            readiness.link(assessmentId, saved);
            after.put("assessmentId", assessmentId);
        }
        audit.record(AuditEntry.of(user.userId(), "BOOKING_CREATED", "Booking", saved.id()).withChange(null, after));
        notifier.toUser(user.userId(), NotificationCategory.BOOKING, "Booking confirmed: " + saved.reference(),
                "Your booking for " + wanted + " on " + slot.date() + " from " + slot.startTime() + " to "
                        + slot.endTime() + " is confirmed. Show reference " + saved.reference() + " at the centre.",
                "/farmer/bookings/" + saved.id());
        return saved;
    }

    /**
     * A farmer cancels their own booking up to the configured cut-off. A centre manager or admin may cancel
     * any confirmed booking at their centre with a reason, for example when the centre must close.
     */
    @Transactional
    public Booking cancel(AuthenticatedUser user, long bookingId, String reason) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        String why = trimToNull(reason);
        if (why != null && why.length() > MAX_REASON) {
            throw ValidationException.single("reason", "Reason must be at most " + MAX_REASON + " characters.");
        }
        boolean owner = isOwner(user, booking);
        if (owner) {
            Slot slot = slots.findById(booking.slotId()).orElseThrow();
            CancellationPolicy policy = settings.cancellationPolicy();
            if (booking.status() == BookingStatus.CONFIRMED
                    && !policy.farmerMayCancel(slot.startsAt(), LocalDateTime.now(clock))) {
                throw new ConflictException("CANCELLATION_CLOSED", "Bookings can be cancelled until "
                        + policy.cutoffHours() + " hours before the slot starts. Please contact the centre.");
            }
        } else {
            if (!access.permissions(user, booking.centreId()).canView()) {
                throw new NotFoundException("Booking", bookingId);
            }
            access.requireManage(user, booking.centreId());
            if (why == null) {
                throw ValidationException.single("reason", "Give a reason so the farmer knows why.");
            }
        }
        Booking cancelled = booking.moveTo(BookingStatus.CANCELLED);
        if (!bookings.changeStatus(cancelled, BookingStatus.CONFIRMED, user.userId(), why)) {
            throw changedMeanwhile();
        }
        slots.release(booking.slotId(), booking.declaredQuantity());
        audit.record(AuditEntry.of(user.userId(), "BOOKING_CANCELLED", "Booking", bookingId)
                .withChange(Map.of("status", booking.status().name()),
                        Map.of("status", cancelled.status().name(), "releasedQuantity", booking.declaredQuantity().toString(),
                                "by", owner ? "FARMER" : "CENTRE"))
                .withReason(why));
        notifier.toFarmer(booking.farmerId(), NotificationCategory.BOOKING, "Booking cancelled: " + booking.reference(),
                owner ? "You cancelled this booking." : "The centre cancelled this booking. Reason: " + why,
                "/farmer/bookings/" + bookingId);
        return cancelled;
    }

    /** Marks a booking whose farmer never arrived, once its slot has ended (FR-6.7). */
    @Transactional
    public Booking markNoShow(AuthenticatedUser user, long bookingId, String reason) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        access.requireView(user, booking.centreId());
        String why = requireReason(reason);
        if (booking.status() == BookingStatus.CHECKED_IN) {
            throw new ConflictException("USE_QUEUE", "This farmer has checked in. Mark the no-show from the queue.");
        }
        Slot slot = slots.findById(booking.slotId()).orElseThrow();
        Booking changed = booking.moveTo(BookingStatus.NO_SHOW);
        if (LocalDateTime.now(clock).isBefore(slot.date().atTime(slot.endTime()))) {
            throw new ConflictException("SLOT_NOT_OVER", "A booking can be marked no-show once its slot has ended.");
        }
        if (!bookings.changeStatus(changed, BookingStatus.CONFIRMED, user.userId(), why)) {
            throw changedMeanwhile();
        }
        audit.record(AuditEntry.of(user.userId(), "BOOKING_NO_SHOW", "Booking", bookingId)
                .withChange(Map.of("status", booking.status().name()), Map.of("status", changed.status().name()))
                .withReason(why));
        notifier.toFarmer(booking.farmerId(), NotificationCategory.BOOKING, "Marked as no-show: " + booking.reference(),
                "The centre recorded that you did not arrive for this booking. Reason: " + why,
                "/farmer/bookings/" + bookingId);
        return changed;
    }

    public boolean isOwner(AuthenticatedUser user, Booking booking) {
        return user.hasRole(Role.FARMER) && farmers.findByUserId(user.userId())
                .map(profile -> profile.id() == booking.farmerId()).orElse(false);
    }

    private void requireBookable(Slot slot) {
        Centre centre = centres.findById(slot.centreId()).orElseThrow();
        Crop crop = crops.findById(slot.cropId()).orElseThrow();
        boolean accepting = centreCrops.find(slot.centreId(), slot.cropId()).map(CentreCrop::accepting).orElse(false);
        if (!centre.active() || !crop.active() || !accepting) {
            throw new ConflictException("NOT_ACCEPTING", centre.name() + " is not taking bookings for " + crop.name() + " now.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (slot.status() != SlotStatus.OPEN) {
            throw new ConflictException("SLOT_CLOSED", "This slot is closed to new bookings.");
        }
        if (slot.hasStarted(now)) {
            throw new ConflictException("SLOT_STARTED", "This slot has already started. Choose a later one.");
        }
        if (slot.remaining().isZero()) {
            throw new ConflictException("SLOT_FULL", "This slot is full. Choose another.");
        }
        if (new RateSchedule(rates.findByCentreAndCrop(slot.centreId(), slot.cropId())).rateOn(slot.date()).isEmpty()) {
            throw new ConflictException("NO_RATE", "No rate is set for this date yet, so it cannot be booked.");
        }
    }

    private String newReference() {
        for (int i = 0; i < REFERENCE_ATTEMPTS; i++) {
            String candidate = BookingReference.generate(random);
            if (!bookings.existsByReference(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique booking reference");
    }

    static String requireReason(String reason) {
        String why = trimToNull(reason);
        if (why == null) {
            throw ValidationException.single("reason", "Give a reason.");
        }
        if (why.length() > MAX_REASON) {
            throw ValidationException.single("reason", "Reason must be at most " + MAX_REASON + " characters.");
        }
        return why;
    }

    static ConflictException changedMeanwhile() {
        return new ConflictException("BOOKING_CHANGED", "This booking was changed by someone else. Reload and try again.");
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
