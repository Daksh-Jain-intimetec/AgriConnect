package com.agriconnect.advisor.web;

import com.agriconnect.advisor.application.ReadinessService;
import com.agriconnect.advisor.domain.ReadinessInput;
import com.agriconnect.advisor.web.AdvisorDtos.AssessRequest;
import com.agriconnect.advisor.web.AdvisorDtos.AssessmentResponse;
import com.agriconnect.advisor.web.AdvisorDtos.AssessmentSummary;
import com.agriconnect.advisor.web.AdvisorDtos.RankedSlotView;
import com.agriconnect.advisor.web.AdvisorDtos.ReadinessNote;
import com.agriconnect.advisor.web.AdvisorDtos.ReadinessOptions;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.web.PageResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Readiness advisor endpoints (section 11.9). Booking from a check uses POST /api/bookings with assessmentId. */
@RestController
public class ReadinessController {

    private final ReadinessService readiness;
    private final CurrentUserProvider currentUser;

    public ReadinessController(ReadinessService readiness, CurrentUserProvider currentUser) {
        this.readiness = readiness;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/readiness/options")
    public ReadinessOptions options(@RequestParam(required = false) Long cropId,
                                    @RequestParam(required = false) Long centreId) {
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        var o = readiness.options(cropId, centreId);
        return new ReadinessOptions(o.crop().id(), o.available(), o.reason(),
                o.rules().map(r -> r.version()).orElse(null),
                o.rules().map(r -> List.copyOf(r.storageMapping().keySet())).orElse(List.of()),
                o.moistureLow(), o.moistureHigh(), o.rules().map(r -> r.moistureMin()).orElse(null),
                o.rules().map(r -> r.moistureMax()).orElse(null), o.rules().map(r -> r.maxDaysSinceHarvest()).orElse(null));
    }

    @PostMapping("/api/readiness/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentResponse assess(@RequestBody AssessRequest request) {
        var user = currentUser.current();
        var saved = readiness.assess(user, new ReadinessInput(request.centreId(), request.cropId(),
                request.moisturePercent(), request.daysSinceHarvest(), request.storageCondition(), request.quantity()));
        return AssessmentResponse.from(readiness.get(user, saved.id()));
    }

    @GetMapping("/api/readiness/assessments/my")
    public PageResponse<AssessmentSummary> mine(@RequestParam(required = false) Integer page,
                                                @RequestParam(required = false) Integer size) {
        return PageResponse.from(readiness.mine(currentUser.current(), PageRequest.of(page, size))
                .map(AssessmentSummary::from));
    }

    @GetMapping("/api/readiness/assessments/{assessmentId}")
    public AssessmentResponse get(@PathVariable long assessmentId) {
        return AssessmentResponse.from(readiness.get(currentUser.current(), assessmentId));
    }

    @GetMapping("/api/readiness/assessments/{assessmentId}/ranked-slots")
    public List<RankedSlotView> rankedSlots(@PathVariable long assessmentId) {
        return AssessmentResponse.from(readiness.get(currentUser.current(), assessmentId)).rankedSlots();
    }

    @GetMapping("/api/bookings/{bookingId}/readiness-note")
    public ResponseEntity<ReadinessNote> note(@PathVariable long bookingId) {
        return readiness.forBooking(currentUser.current(), bookingId)
                .map(a -> ResponseEntity.ok(ReadinessNote.from(a)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
