package com.agriconnect.booking.domain;

import java.time.LocalDate;

/**
 * Filters for a centre's booking list (FR-5.8). text matches a booking reference exactly, or part of the
 * farmer's name or mobile number.
 */
public record BookingSearch(long centreId, LocalDate date, BookingStatus status, String text) {
}
