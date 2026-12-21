package com.agriconnect.slot.domain;

import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A manager's request to create slots in bulk: every chosen weekday between two dates, once per time window,
 * each with the same capacity. Managers configure schedules this way instead of hard-coded timetables.
 */
public record SlotPlan(LocalDate from, LocalDate to, Set<DayOfWeek> weekdays, List<TimeWindow> windows,
                       BigDecimal capacity) {

    public static final int MAX_DAYS = 92;
    public static final int MAX_SLOTS = 500;

    public SlotPlan {
        weekdays = weekdays == null ? Set.of() : Set.copyOf(weekdays);
        windows = windows == null ? List.of() : List.copyOf(windows);
    }

    /** Validates the plan and returns every (date, window) pair it describes. */
    public List<Occurrence> expand(LocalDate today) {
        Validator validator = new Validator()
                .required("from", from, "From date")
                .required("to", to, "To date")
                .check(from == null || !from.isBefore(today), "from", "Slots cannot start in the past.")
                .check(from == null || to == null || !to.isBefore(from), "to", "To date cannot be before from date.")
                .check(from == null || to == null || ChronoUnit.DAYS.between(from, to) < MAX_DAYS, "to",
                        "Plan at most " + MAX_DAYS + " days at a time.")
                .check(!weekdays.isEmpty(), "weekdays", "Choose at least one weekday.")
                .check(!windows.isEmpty(), "windows", "Add at least one time window.")
                .required("capacity", capacity, "Capacity")
                .positive("capacity", capacity, "Capacity")
                .check(capacity == null || capacity.scale() <= 2, "capacity", "Use at most two decimal places.");
        for (int i = 0; i < windows.size(); i++) {
            TimeWindow window = windows.get(i);
            boolean valid = window != null && window.isValid();
            validator.check(valid, "windows[" + i + "].end", "End time must be later than start time.");
            for (int j = 0; valid && j < i; j++) {
                TimeWindow earlier = windows.get(j);
                if (earlier != null && earlier.isValid() && earlier.overlaps(window)) {
                    validator.check(false, "windows[" + i + "].start", "This window overlaps window " + (j + 1) + ".");
                }
            }
        }
        validator.throwIfInvalid();
        List<Occurrence> result = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            if (weekdays.contains(day.getDayOfWeek())) {
                for (TimeWindow window : windows) {
                    result.add(new Occurrence(day, window));
                }
            }
        }
        new Validator()
                .check(!result.isEmpty(), "weekdays", "None of the chosen weekdays fall between these dates.")
                .check(result.size() <= MAX_SLOTS, "to", "This would create " + result.size()
                        + " slots; the limit is " + MAX_SLOTS + " per plan.")
                .throwIfInvalid();
        return result;
    }

    public Quantity capacityQuantity() {
        return Quantity.of(capacity);
    }

    public record Occurrence(LocalDate date, TimeWindow window) {
    }
}
