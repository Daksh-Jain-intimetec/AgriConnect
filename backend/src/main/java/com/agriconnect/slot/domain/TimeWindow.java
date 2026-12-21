package com.agriconnect.slot.domain;

import java.time.LocalTime;

/** A daily time window such as 09:00-11:00. End must be later than start (FR-4.2). */
public record TimeWindow(LocalTime start, LocalTime end) {

    public boolean isValid() {
        return start != null && end != null && end.isAfter(start);
    }

    public boolean overlaps(TimeWindow other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
