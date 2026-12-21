package com.agriconnect.slot.web;

import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.slot.application.SlotPlanningService;
import com.agriconnect.slot.web.SlotDtos.CapacityRequest;
import com.agriconnect.slot.web.SlotDtos.PlanRequest;
import com.agriconnect.slot.web.SlotDtos.PlanResultView;
import com.agriconnect.slot.web.SlotDtos.ReasonRequest;
import com.agriconnect.slot.web.SlotDtos.SlotView;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Slot planning for one centre. The service checks the caller's assignment on every call. */
@RestController
@RequestMapping("/api/centres/{centreId}/slots")
public class SlotController {

    private final SlotPlanningService planning;
    private final CurrentUserProvider currentUser;

    public SlotController(SlotPlanningService planning, CurrentUserProvider currentUser) {
        this.planning = planning;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<SlotView> list(@PathVariable long centreId, @RequestParam(required = false) Long cropId,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return planning.list(currentUser.current(), centreId, cropId, from, to).stream().map(SlotView::from).toList();
    }

    @PostMapping("/plan")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResultView plan(@PathVariable long centreId, @RequestBody PlanRequest request) {
        var result = planning.plan(currentUser.current(), centreId, request.cropId(), request.toPlan());
        return new PlanResultView(result.created(), result.skipped());
    }

    @PutMapping("/{slotId}/capacity")
    public SlotView changeCapacity(@PathVariable long centreId, @PathVariable long slotId,
                                   @RequestBody CapacityRequest request) {
        return SlotView.from(planning.changeCapacity(currentUser.current(), centreId, slotId, request.capacity()));
    }

    @PostMapping("/{slotId}/close")
    public SlotView close(@PathVariable long centreId, @PathVariable long slotId,
                          @RequestBody(required = false) ReasonRequest request) {
        return SlotView.from(planning.close(currentUser.current(), centreId, slotId, reason(request)));
    }

    @PostMapping("/{slotId}/reopen")
    public SlotView reopen(@PathVariable long centreId, @PathVariable long slotId) {
        return SlotView.from(planning.reopen(currentUser.current(), centreId, slotId));
    }

    @PostMapping("/{slotId}/remove")
    public SlotView remove(@PathVariable long centreId, @PathVariable long slotId,
                           @RequestBody(required = false) ReasonRequest request) {
        return SlotView.from(planning.remove(currentUser.current(), centreId, slotId, reason(request)));
    }

    private static String reason(ReasonRequest request) {
        return request == null ? null : request.reason();
    }
}
