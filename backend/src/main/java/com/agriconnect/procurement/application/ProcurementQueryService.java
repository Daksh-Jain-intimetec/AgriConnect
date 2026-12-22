package com.agriconnect.procurement.application;

import com.agriconnect.booking.application.BookingAssembler;
import com.agriconnect.booking.application.BookingSummary;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.CentrePermissions;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.payment.application.PaymentService;
import com.agriconnect.payment.domain.Payment;
import com.agriconnect.procurement.domain.Procurement;
import com.agriconnect.procurement.domain.ProcurementRepository;
import com.agriconnect.procurement.domain.ProcurementSearch;
import com.agriconnect.procurement.domain.ProcurementStatus;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Procurement reads for farmers (results page, FR-7.7) and centre staff (approvals page). */
@Service
public class ProcurementQueryService {

    private final ProcurementRepository procurements;
    private final BookingRepository bookings;
    private final BookingAssembler assembler;
    private final PaymentService payments;
    private final FarmerProfileRepository farmers;
    private final CentreAccessPolicy access;

    public ProcurementQueryService(ProcurementRepository procurements, BookingRepository bookings,
                                   BookingAssembler assembler, PaymentService payments,
                                   FarmerProfileRepository farmers, CentreAccessPolicy access) {
        this.procurements = procurements;
        this.bookings = bookings;
        this.assembler = assembler;
        this.payments = payments;
        this.farmers = farmers;
        this.access = access;
    }

    /** What happened to a booking after inspection, for its farmer or the centre's staff. */
    @Transactional(readOnly = true)
    public BookingOutcome forBooking(AuthenticatedUser user, long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        boolean owner = isOwner(user, booking.farmerId());
        CentrePermissions permissions = access.permissions(user, booking.centreId());
        if (!owner && !permissions.canView()) {
            throw new NotFoundException("Booking", bookingId);
        }
        Optional<Procurement> procurement = procurements.findByBooking(bookingId);
        Optional<Payment> payment = procurement.flatMap(p -> payments.forProcurement(p.id()));
        BookingSummary summary = assembler.one(booking, false);
        boolean eligible = booking.status() == BookingStatus.INSPECTED && procurement.isEmpty()
                && summary.inspection().map(i -> i.decision() != InspectionDecision.REJECTED).orElse(false);
        boolean pending = procurement.map(p -> p.status() == ProcurementStatus.PENDING_APPROVAL).orElse(false);
        var actions = new OutcomeActions(!owner && eligible, !owner && pending && permissions.canManage());
        return new BookingOutcome(procurement, payment, actions);
    }

    @Transactional(readOnly = true)
    public Page<ProcurementItem> mine(AuthenticatedUser user, PageRequest pageRequest) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("Only farmers have procurement results.");
        }
        return farmers.findByUserId(user.userId())
                .map(profile -> withContext(procurements.search(new ProcurementSearch(null, profile.id(), null),
                        pageRequest), false))
                .orElseGet(() -> new Page<>(List.of(), pageRequest.page(), pageRequest.size(), 0));
    }

    @Transactional(readOnly = true)
    public Page<ProcurementItem> forCentre(AuthenticatedUser user, long centreId, ProcurementStatus status,
                                           PageRequest pageRequest) {
        access.requireView(user, centreId);
        return withContext(procurements.search(new ProcurementSearch(centreId, null, status), pageRequest), true);
    }

    /** Inspected bookings with accepted produce that nobody has prepared a procurement for yet. */
    @Transactional(readOnly = true)
    public Page<BookingSummary> awaiting(AuthenticatedUser user, long centreId, PageRequest pageRequest) {
        access.requireView(user, centreId);
        Page<Long> ids = procurements.bookingsAwaitingProcurement(centreId, pageRequest);
        Map<Long, Booking> byId = bookings.findByIds(ids.items()).stream()
                .collect(Collectors.toMap(Booking::id, Function.identity()));
        List<Booking> ordered = ids.items().stream().map(byId::get).filter(java.util.Objects::nonNull).toList();
        return new Page<>(assembler.many(ordered, true), ids.page(), ids.size(), ids.totalItems());
    }

    @Transactional(readOnly = true)
    public ProcurementItem details(AuthenticatedUser user, long procurementId) {
        Procurement procurement = procurements.findById(procurementId)
                .orElseThrow(() -> new NotFoundException("Procurement", procurementId));
        boolean owner = isOwner(user, procurement.farmerId());
        if (!owner && !access.permissions(user, procurement.centreId()).canView()) {
            throw new NotFoundException("Procurement", procurementId);
        }
        return withContext(new Page<>(List.of(procurement), 0, 1, 1), !owner).items().get(0);
    }

    private Page<ProcurementItem> withContext(Page<Procurement> page, boolean withFarmer) {
        List<Long> bookingIds = page.items().stream().map(Procurement::bookingId).toList();
        Map<Long, BookingSummary> summaries = assembler.many(bookings.findByIds(bookingIds), withFarmer).stream()
                .collect(Collectors.toMap(s -> s.booking().id(), Function.identity()));
        Map<Long, Payment> paymentByProcurement = payments.forProcurements(
                        page.items().stream().map(Procurement::id).toList()).stream()
                .collect(Collectors.toMap(Payment::procurementId, Function.identity()));
        return page.map(p -> new ProcurementItem(p, summaries.get(p.bookingId()),
                Optional.ofNullable(paymentByProcurement.get(p.id()))));
    }

    private boolean isOwner(AuthenticatedUser user, long farmerId) {
        return user.hasRole(Role.FARMER) && farmers.findByUserId(user.userId())
                .map(profile -> profile.id() == farmerId).orElse(false);
    }

    public record ProcurementItem(Procurement procurement, BookingSummary booking, Optional<Payment> payment) {
    }

    public record BookingOutcome(Optional<Procurement> procurement, Optional<Payment> payment, OutcomeActions actions) {
    }

    /** What the viewer may do next on this booking's procurement. */
    public record OutcomeActions(boolean canPrepare, boolean canDecide) {
    }
}
