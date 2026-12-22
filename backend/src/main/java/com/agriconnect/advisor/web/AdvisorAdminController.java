package com.agriconnect.advisor.web;

import com.agriconnect.advisor.application.AccuracyReportService;
import com.agriconnect.advisor.application.AccuracyReportService.AccuracyReport;
import com.agriconnect.advisor.application.AiGateService;
import com.agriconnect.advisor.application.ForecastService;
import com.agriconnect.advisor.application.ForecastService.Forecast;
import com.agriconnect.advisor.application.RuleSetService;
import com.agriconnect.advisor.web.AdvisorDtos.CentreGateView;
import com.agriconnect.advisor.web.AdvisorDtos.GateChangeRequest;
import com.agriconnect.advisor.web.AdvisorDtos.ReasonRequest;
import com.agriconnect.advisor.web.AdvisorDtos.RuleSetRequest;
import com.agriconnect.advisor.web.AdvisorDtos.RuleSetView;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Rule sets, the AI gate, the accuracy report and demand forecasting. */
@RestController
public class AdvisorAdminController {

    private final RuleSetService ruleSets;
    private final AiGateService gate;
    private final AccuracyReportService accuracy;
    private final ForecastService forecasts;
    private final CurrentUserProvider currentUser;

    public AdvisorAdminController(RuleSetService ruleSets, AiGateService gate, AccuracyReportService accuracy,
                                  ForecastService forecasts, CurrentUserProvider currentUser) {
        this.ruleSets = ruleSets;
        this.gate = gate;
        this.accuracy = accuracy;
        this.forecasts = forecasts;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/admin/readiness/rule-sets")
    public List<RuleSetView> ruleSets(@RequestParam(required = false) Long cropId) {
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        return ruleSets.versions(currentUser.current(), cropId).stream().map(RuleSetView::from).toList();
    }

    @PostMapping("/api/admin/readiness/rule-sets")
    @ResponseStatus(HttpStatus.CREATED)
    public RuleSetView createRuleSet(@RequestParam(required = false) Long cropId, @RequestBody RuleSetRequest request) {
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        return RuleSetView.from(ruleSets.create(currentUser.current(), cropId, request.terms(), request.activate()));
    }

    @PostMapping("/api/admin/readiness/rule-sets/{ruleSetId}/activate")
    public RuleSetView activate(@PathVariable long ruleSetId, @RequestBody(required = false) ReasonRequest request) {
        return RuleSetView.from(ruleSets.activate(currentUser.current(), ruleSetId,
                request == null ? null : request.reason()));
    }

    @PostMapping("/api/admin/readiness/rule-sets/{ruleSetId}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable long ruleSetId, @RequestBody(required = false) ReasonRequest request) {
        ruleSets.deactivate(currentUser.current(), ruleSetId, request == null ? null : request.reason());
    }

    @GetMapping("/api/admin/ai-enablement")
    public List<CentreGateView> gates() {
        return gate.all(currentUser.current()).stream()
                .map(g -> new CentreGateView(g.centre().id(), g.centre().code(), g.centre().name(), g.centre().active(),
                        AiStatusView.from(g.gate()), g.gate().adminDisabled()))
                .toList();
    }

    @PostMapping("/api/admin/ai-enablement/recount")
    public List<CentreGateView> recount() {
        gate.recountNow(currentUser.current());
        return gates();
    }

    @PutMapping("/api/admin/ai-enablement/{centreId}")
    public AiStatusView setGate(@PathVariable long centreId, @RequestBody GateChangeRequest request) {
        return AiStatusView.from(gate.setAdminDisabled(currentUser.current(), centreId, request.disabled(),
                request.reason()));
    }

    /** Any signed-in user may see whether AI features are available at a centre (FR-12.9). */
    @GetMapping("/api/centres/{centreId}/ai-status")
    public AiStatusView aiStatus(@PathVariable long centreId) {
        return AiStatusView.from(gate.status(centreId));
    }

    @GetMapping("/api/reports/readiness-accuracy")
    public AccuracyReport accuracy(@RequestParam(required = false) Long centreId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return accuracy.report(currentUser.current(), centreId, from, to);
    }

    @GetMapping("/api/centres/{centreId}/forecast")
    public ForecastView forecast(@PathVariable long centreId, @RequestParam(required = false) Long cropId,
                                 @RequestParam(required = false) Integer days) {
        Forecast f = forecasts.forecast(currentUser.current(), centreId, cropId, days);
        return new ForecastView(f.centreId(), f.crop().id(), f.crop().name(), f.crop().unit().name(), f.windowWeeks(),
                f.meanAbsoluteError(), f.days().stream().map(d -> new DayView(d.date(), d.estimate(), d.bookedSoFar()))
                .toList(), true, "Estimated from the average booked quantity on the same weekday over the last "
                + f.windowWeeks() + " weeks. Review before changing capacity.");
    }

    public record DayView(LocalDate date, BigDecimal estimate, BigDecimal bookedSoFar) {
    }

    public record ForecastView(long centreId, long cropId, String cropName, String unit, int windowWeeks,
                               BigDecimal meanAbsoluteError, List<DayView> days, boolean estimate, String method) {
    }
}
