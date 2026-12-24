package com.agriconnect.slot.web;

import com.agriconnect.advisor.application.AiGateService;
import com.agriconnect.advisor.web.AiStatusView;
import com.agriconnect.slot.application.SlotDirectoryService;
import com.agriconnect.slot.web.SlotDtos.CentreOptionView;
import com.agriconnect.slot.web.SlotDtos.SlotOptionView;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Where a farmer can book: centres accepting a crop, and their open slots with the applicable rate. */
@RestController
@RequestMapping("/api/directory")
public class SlotDirectoryController {

    private final SlotDirectoryService directory;
    private final AiGateService gate;
    private final Clock clock;

    public SlotDirectoryController(SlotDirectoryService directory, AiGateService gate, Clock clock) {
        this.directory = directory;
        this.gate = gate;
        this.clock = clock;
    }

    @GetMapping("/centres")
    public List<CentreOptionView> centres(@RequestParam(required = false) Long cropId,
                                          @RequestParam(required = false) Long stateId,
                                          @RequestParam(required = false) Long districtId,
                                          @RequestParam(required = false) String q) {
        LocalDate today = LocalDate.now(clock);
        var options = directory.centresFor(cropId, stateId, districtId, q);
        var gates = gate.statuses(options.stream().map(o -> o.centre().id()).toList());
        return options.stream()
                .map(o -> CentreOptionView.from(o, today, AiStatusView.from(gates.get(o.centre().id()))))
                .toList();
    }

    @GetMapping("/centres/{centreId}/slots")
    public List<SlotOptionView> slots(@PathVariable long centreId, @RequestParam(required = false) Long cropId,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate today = LocalDate.now(clock);
        return directory.slotsFor(centreId, cropId, from, to).stream().map(o -> SlotOptionView.from(o, today)).toList();
    }
}
