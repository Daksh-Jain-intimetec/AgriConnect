package com.agriconnect.inspection.web;

import com.agriconnect.booking.web.BookingDtos.InspectionRequest;
import com.agriconnect.booking.web.BookingDtos.InspectionView;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.inspection.application.InspectionService;
import com.agriconnect.inspection.domain.InspectionDecision;
import com.agriconnect.inspection.domain.InspectionInput;
import com.agriconnect.shared.domain.ValidationException;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InspectionController {

    private final InspectionService inspections;
    private final CurrentUserProvider currentUser;

    public InspectionController(InspectionService inspections, CurrentUserProvider currentUser) {
        this.inspections = inspections;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/inspections")
    @ResponseStatus(HttpStatus.CREATED)
    public InspectionView record(@RequestBody InspectionRequest request) {
        var input = new InspectionInput(request.actualQuantity(), request.acceptedQuantity(), request.observations(),
                request.grade(), decision(request.decision()), request.remarks());
        return InspectionView.from(inspections.record(currentUser.current(), request.bookingId(), input));
    }

    @GetMapping("/api/bookings/{bookingId}/inspections")
    public List<InspectionView> forBooking(@PathVariable long bookingId) {
        return inspections.forBooking(currentUser.current(), bookingId).stream().map(InspectionView::from).toList();
    }

    private static InspectionDecision decision(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return InspectionDecision.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ValidationException.single("decision", "Choose Accepted, Partially accepted or Rejected.");
        }
    }
}
