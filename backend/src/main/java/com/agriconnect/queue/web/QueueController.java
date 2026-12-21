package com.agriconnect.queue.web;

import com.agriconnect.booking.web.BookingDtos.BookingView;
import com.agriconnect.booking.web.BookingDtos.QueueRef;
import com.agriconnect.booking.web.BookingDtos.QueueRowView;
import com.agriconnect.booking.web.BookingDtos.ReasonRequest;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.queue.application.QueueService;
import com.agriconnect.queue.application.QueueService.QueueRow;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Check-in and queue endpoints for centre staff. */
@RestController
public class QueueController {

    private final QueueService queue;
    private final CurrentUserProvider currentUser;

    public QueueController(QueueService queue, CurrentUserProvider currentUser) {
        this.queue = queue;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/queue/check-in/{bookingId}")
    @ResponseStatus(HttpStatus.CREATED)
    public QueueRowView checkIn(@PathVariable long bookingId) {
        return view(queue.checkIn(currentUser.current(), bookingId));
    }

    @GetMapping("/api/centres/{centreId}/queue")
    public List<QueueRowView> forDay(@PathVariable long centreId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return queue.forDay(currentUser.current(), centreId, date).stream().map(QueueController::view).toList();
    }

    @PostMapping("/api/centres/{centreId}/queue/call-next")
    public QueueRowView callNext(@PathVariable long centreId) {
        return view(queue.callNext(currentUser.current(), centreId));
    }

    @PostMapping("/api/queue/{entryId}/call")
    public QueueRowView call(@PathVariable long entryId) {
        return view(queue.call(currentUser.current(), entryId));
    }

    @PostMapping("/api/queue/{entryId}/start")
    public QueueRowView start(@PathVariable long entryId) {
        return view(queue.startService(currentUser.current(), entryId));
    }

    @PostMapping("/api/queue/{entryId}/no-show")
    public QueueRowView noShow(@PathVariable long entryId, @RequestBody(required = false) ReasonRequest request) {
        return view(queue.markNoShow(currentUser.current(), entryId, request == null ? null : request.reason()));
    }

    private static QueueRowView view(QueueRow row) {
        return new QueueRowView(QueueRef.from(row.entry()), BookingView.from(row.summary()));
    }
}
