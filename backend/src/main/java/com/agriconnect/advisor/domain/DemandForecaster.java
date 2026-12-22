package com.agriconnect.advisor.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * In-house demand estimate (section 10.3): for each future date, the average booked quantity on the same weekday
 * over the previous few weeks. Accuracy is the mean absolute error (MAE) of the same method replayed over recent
 * days whose actual demand is known. No machine-learning library is used.
 */
public final class DemandForecaster {

    public static final int SCALE = 2;
    private static final int DAYS_PER_WEEK = 7;

    private final int windowWeeks;

    public DemandForecaster(int windowWeeks) {
        if (windowWeeks < 1) {
            throw new IllegalArgumentException("windowWeeks must be at least 1");
        }
        this.windowWeeks = windowWeeks;
    }

    /**
     * Days of history to load before today: one window to evaluate against, one window before it to predict from,
     * and enough extra weeks that a day far in the horizon still has a full window of known weeks.
     */
    public int historyDays(int horizonDays) {
        return 2 * windowWeeks * DAYS_PER_WEEK + horizonDays;
    }

    /**
     * Average of the last {@code windowWeeks} same-weekday quantities that are known, meaning dated before
     * {@code knownBefore}. Weeks without bookings count as zero.
     */
    public BigDecimal estimate(LocalDate day, Map<LocalDate, BigDecimal> history, LocalDate knownBefore) {
        BigDecimal sum = BigDecimal.ZERO;
        int used = 0;
        for (LocalDate d = day.minusWeeks(1); used < windowWeeks; d = d.minusWeeks(1)) {
            if (d.isBefore(knownBefore)) {
                sum = sum.add(history.getOrDefault(d, BigDecimal.ZERO));
                used++;
            }
        }
        return sum.divide(BigDecimal.valueOf(windowWeeks), SCALE, RoundingMode.HALF_UP);
    }

    /** Estimates for {@code days} days from {@code firstDay}, using only history before {@code firstDay}. */
    public List<DayEstimate> forecast(LocalDate firstDay, int days, Map<LocalDate, BigDecimal> history) {
        List<DayEstimate> estimates = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate day = firstDay.plusDays(i);
            estimates.add(new DayEstimate(day, estimate(day, history, firstDay)));
        }
        return estimates;
    }

    /** MAE over the window of days before {@code today}, each predicted only from the weeks before it. */
    public BigDecimal meanAbsoluteError(LocalDate today, Map<LocalDate, BigDecimal> history) {
        int days = windowWeeks * DAYS_PER_WEEK;
        BigDecimal totalError = BigDecimal.ZERO;
        for (int i = 1; i <= days; i++) {
            LocalDate day = today.minusDays(i);
            BigDecimal actual = history.getOrDefault(day, BigDecimal.ZERO);
            totalError = totalError.add(estimate(day, history, day).subtract(actual).abs());
        }
        return totalError.divide(BigDecimal.valueOf(days), SCALE, RoundingMode.HALF_UP);
    }

    public record DayEstimate(LocalDate date, BigDecimal quantity) {
    }
}
