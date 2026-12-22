package com.agriconnect.procurement.web;

import com.agriconnect.booking.web.BookingDtos.BookingView;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.procurement.application.ProcurementQueryService;
import com.agriconnect.procurement.application.ProcurementService;
import com.agriconnect.procurement.domain.ProcurementStatus;
import com.agriconnect.procurement.web.ProcurementDtos.ApproveRequest;
import com.agriconnect.procurement.web.ProcurementDtos.DeclineRequest;
import com.agriconnect.procurement.web.ProcurementDtos.OutcomeView;
import com.agriconnect.procurement.web.ProcurementDtos.PrepareRequest;
import com.agriconnect.procurement.web.ProcurementDtos.ProcurementItemView;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.web.PageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Procurement and approval endpoints (Module 8). */
@RestController
public class ProcurementController {

    private final ProcurementService procurements;
    private final ProcurementQueryService queries;
    private final CurrentUserProvider currentUser;

    public ProcurementController(ProcurementService procurements, ProcurementQueryService queries,
                                 CurrentUserProvider currentUser) {
        this.procurements = procurements;
        this.queries = queries;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/procurements")
    @ResponseStatus(HttpStatus.CREATED)
    public ProcurementItemView prepare(@RequestBody PrepareRequest request) {
        if (request.bookingId() == null) {
            throw ValidationException.single("bookingId", "Choose a booking.");
        }
        var user = currentUser.current();
        var saved = procurements.prepare(user, request.bookingId(), request.approvedQuantity(),
                request.adjustmentReason());
        return ProcurementItemView.from(queries.details(user, saved.id()));
    }

    @GetMapping("/api/procurements/{procurementId}")
    public ProcurementItemView details(@PathVariable long procurementId) {
        return ProcurementItemView.from(queries.details(currentUser.current(), procurementId));
    }

    @PostMapping("/api/procurements/{procurementId}/approve")
    public ProcurementItemView approve(@PathVariable long procurementId,
                                       @RequestBody(required = false) ApproveRequest request) {
        var user = currentUser.current();
        procurements.approve(user, procurementId, request == null ? null : request.approvedQuantity(),
                request == null ? null : request.adjustmentReason());
        return ProcurementItemView.from(queries.details(user, procurementId));
    }

    @PostMapping("/api/procurements/{procurementId}/decline")
    public ProcurementItemView decline(@PathVariable long procurementId,
                                       @RequestBody(required = false) DeclineRequest request) {
        var user = currentUser.current();
        procurements.decline(user, procurementId, request == null ? null : request.reason());
        return ProcurementItemView.from(queries.details(user, procurementId));
    }

    @GetMapping("/api/procurements/my")
    public PageResponse<ProcurementItemView> mine(@RequestParam(required = false) Integer page,
                                                  @RequestParam(required = false) Integer size) {
        return PageResponse.from(queries.mine(currentUser.current(), PageRequest.of(page, size))
                .map(ProcurementItemView::from));
    }

    @GetMapping("/api/bookings/{bookingId}/procurement")
    public OutcomeView forBooking(@PathVariable long bookingId) {
        return OutcomeView.from(queries.forBooking(currentUser.current(), bookingId));
    }

    @GetMapping("/api/centres/{centreId}/procurements")
    public PageResponse<ProcurementItemView> forCentre(@PathVariable long centreId,
                                                       @RequestParam(required = false) ProcurementStatus status,
                                                       @RequestParam(required = false) Integer page,
                                                       @RequestParam(required = false) Integer size) {
        return PageResponse.from(queries.forCentre(currentUser.current(), centreId, status, PageRequest.of(page, size))
                .map(ProcurementItemView::from));
    }

    @GetMapping("/api/centres/{centreId}/procurements/awaiting")
    public PageResponse<BookingView> awaiting(@PathVariable long centreId,
                                              @RequestParam(required = false) Integer page,
                                              @RequestParam(required = false) Integer size) {
        return PageResponse.from(queries.awaiting(currentUser.current(), centreId, PageRequest.of(page, size))
                .map(BookingView::from));
    }
}
