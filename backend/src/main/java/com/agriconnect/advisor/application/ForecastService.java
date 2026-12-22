package com.agriconnect.advisor.application;

import com.agriconnect.advisor.domain.AdvisorQueries;
import com.agriconnect.advisor.domain.DemandForecaster;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Demand forecasting (FR-12.1), only at centres past the AI gate. The numbers are estimates for a manager to review
 * before changing capacity; nothing is changed automatically.
 */
@Service
public class ForecastService {

    static final int DEFAULT_WINDOW_WEEKS = 4;
    static final int DEFAULT_HORIZON_DAYS = 14;
    static final int MAX_HORIZON_DAYS = 30;

    private final AdvisorQueries queries;
    private final AiGateService gate;
    private final CentreAccessPolicy access;
    private final CropRepository crops;
    private final SettingsReader settings;
    private final Clock clock;

    public ForecastService(AdvisorQueries queries, AiGateService gate, CentreAccessPolicy access, CropRepository crops,
                           SettingsReader settings, Clock clock) {
        this.queries = queries;
        this.gate = gate;
        this.access = access;
        this.crops = crops;
        this.settings = settings;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Forecast forecast(AuthenticatedUser user, long centreId, Long cropId, Integer horizonDays) {
        access.requireView(user, centreId);
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        Crop crop = crops.findById(cropId).orElseThrow(() -> new NotFoundException("Crop", cropId));
        int horizon = horizonDays == null ? DEFAULT_HORIZON_DAYS : horizonDays;
        if (horizon < 1 || horizon > MAX_HORIZON_DAYS) {
            throw ValidationException.single("days", "Choose 1 to " + MAX_HORIZON_DAYS + " days.");
        }
        gate.requireOpen(centreId);
        int window = settings.integer(SettingDefinition.FORECAST_WINDOW_WEEKS, DEFAULT_WINDOW_WEEKS);
        DemandForecaster forecaster = new DemandForecaster(window);
        LocalDate today = LocalDate.now(clock);
        Map<LocalDate, BigDecimal> history = queries.dailyBookedQuantity(centreId, cropId,
                today.minusDays(forecaster.historyDays(horizon)), today.plusDays(horizon));
        Map<LocalDate, BigDecimal> past = new java.util.TreeMap<>(history).headMap(today);
        List<DayForecast> days = forecaster.forecast(today, horizon, past).stream()
                .map(e -> new DayForecast(e.date(), e.quantity(), history.getOrDefault(e.date(), BigDecimal.ZERO)))
                .toList();
        return new Forecast(centreId, crop, window, forecaster.meanAbsoluteError(today, past), days);
    }

    /** bookedSoFar is what is already booked for that day, for comparison with the estimate. */
    public record DayForecast(LocalDate date, BigDecimal estimate, BigDecimal bookedSoFar) {
    }

    public record Forecast(long centreId, Crop crop, int windowWeeks, BigDecimal meanAbsoluteError,
                           List<DayForecast> days) {
    }
}
