package com.agriconnect.advisor.domain;

import com.agriconnect.shared.domain.Quantity;
import java.time.LocalDate;
import java.time.LocalTime;

/** A bookable slot the advisor may rank, with the historical wait band for its weekday and start time. */
public record SlotCandidate(long slotId, LocalDate date, LocalTime start, LocalTime end, Quantity remaining,
                            WaitBand waitBand) {
}
