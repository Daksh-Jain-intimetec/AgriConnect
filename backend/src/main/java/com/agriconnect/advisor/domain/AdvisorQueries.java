package com.agriconnect.advisor.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** Read-only history the advisor learns from. */
public interface AdvisorQueries {

    /** Past inspections at a centre for a crop whose moisture falls in the band, under these rules. */
    Evidence evidence(long centreId, long cropId, RuleSet rules, MoistureBand band);

    /** Average minutes from check-in to call, by weekday and slot start time, for queue entries since a date. */
    Map<WaitKey, Double> averageWaits(long centreId, LocalDate since);

    /** Assessments linked to inspected bookings: predicted band against the actual decision (FR-13.11). */
    List<AccuracyRow> accuracy(Long centreId, LocalDate from, LocalDate to);

    /** Booked quantity per slot date at a centre for a crop (cancelled bookings excluded). */
    Map<LocalDate, java.math.BigDecimal> dailyBookedQuantity(long centreId, long cropId, LocalDate from, LocalDate to);

    record WaitKey(DayOfWeek day, LocalTime start) {
    }

    record AccuracyRow(long centreId, int ruleSetVersion, long cropId, AcceptanceBand predicted, String decision,
                       long count) {
    }
}
