package com.agriconnect.booking.web;

import com.agriconnect.booking.application.BookingQueryService;
import com.agriconnect.booking.application.BookingService;
import com.agriconnect.booking.domain.BookingSearch;
import com.agriconnect.booking.domain.BookingStatus;
import com.agriconnect.booking.web.BookingDtos.BookRequest;
import com.agriconnect.booking.web.BookingDtos.BookingDetailView;
import com.agriconnect.booking.web.BookingDtos.BookingView;
import com.agriconnect.booking.web.BookingDtos.DaySummaryView;
import com.agriconnect.booking.web.BookingDtos.ReasonRequest;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.web.PageResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Booking endpoints. The farmer is always taken from the token, never from the request body (FR-5.3). */
@RestController
public class BookingController {

    private final BookingService bookings;
    private final BookingQueryService queries;
    private final CurrentUserProvider currentUser;

    public BookingController(BookingService bookings, BookingQueryService queries, CurrentUserProvider currentUser) {
        this.bookings = bookings;
        this.queries = queries;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDetailView book(@RequestBody BookRequest request) {
        var user = currentUser.current();
        var booking = bookings.book(user, request.slotId(), request.quantity(), request.assessmentId());
        return BookingDetailView.from(queries.details(user, booking.id()));
    }

    @GetMapping("/api/bookings/my")
    public PageResponse<BookingView> mine(@RequestParam(required = false) BookingStatus status,
                                          @RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size) {
        return PageResponse.from(queries.myBookings(currentUser.current(), status, PageRequest.of(page, size))
                .map(BookingView::from));
    }

    @GetMapping("/api/bookings/{bookingId}")
    public BookingDetailView details(@PathVariable long bookingId) {
        return BookingDetailView.from(queries.details(currentUser.current(), bookingId));
    }

    @GetMapping("/api/bookings/by-reference/{reference}")
    public BookingDetailView byReference(@PathVariable String reference) {
        return BookingDetailView.from(queries.byReference(currentUser.current(), reference));
    }

    @PostMapping("/api/bookings/{bookingId}/cancel")
    public BookingDetailView cancel(@PathVariable long bookingId, @RequestBody(required = false) ReasonRequest request) {
        var user = currentUser.current();
        bookings.cancel(user, bookingId, request == null ? null : request.reason());
        return BookingDetailView.from(queries.details(user, bookingId));
    }

    @PostMapping("/api/bookings/{bookingId}/no-show")
    public BookingDetailView noShow(@PathVariable long bookingId, @RequestBody(required = false) ReasonRequest request) {
        var user = currentUser.current();
        bookings.markNoShow(user, bookingId, request == null ? null : request.reason());
        return BookingDetailView.from(queries.details(user, bookingId));
    }

    @GetMapping("/api/centres/{centreId}/bookings")
    public PageResponse<BookingView> centreBookings(
            @PathVariable long centreId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) BookingStatus status, @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
        var search = new BookingSearch(centreId, date, status, q);
        return PageResponse.from(queries.centreBookings(currentUser.current(), search, PageRequest.of(page, size))
                .map(BookingView::from));
    }

    @GetMapping("/api/centres/{centreId}/day-summary")
    public DaySummaryView daySummary(@PathVariable long centreId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return DaySummaryView.from(queries.daySummary(currentUser.current(), centreId, date));
    }
}
