package com.agriconnect.requirement.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A centre telling farmers it wants a crop between two dates, optionally how much. Farmers in the centre's district
 * who grow the crop are notified when it is published. Closing it stops it showing to farmers.
 */
public record CropRequirement(Long id, long centreId, long cropId, BigDecimal quantity, LocalDate neededFrom,
                              LocalDate neededTo, String note, RequirementStatus status, int farmersNotified,
                              long createdBy, Instant createdAt, Long closedBy, Instant closedAt) {

    public static final int NOTE_MAX = 300;
    public static final int MAX_DAYS_AHEAD = 366;

    public CropRequirement {
        Objects.requireNonNull(neededFrom);
        Objects.requireNonNull(neededTo);
        Objects.requireNonNull(status);
        Objects.requireNonNull(createdAt);
    }

    public static CropRequirement publish(long centreId, long cropId, BigDecimal quantity, LocalDate from,
                                          LocalDate to, String note, long createdBy, LocalDate today, Instant now) {
        new Validator()
                .required("neededFrom", from, "From date")
                .required("neededTo", to, "To date")
                .check(quantity == null || quantity.signum() > 0, "quantity", "Quantity must be more than zero.")
                .check(quantity == null || quantity.scale() <= Quantity.SCALE, "quantity",
                        "Use at most two decimal places.")
                .check(to == null || !to.isBefore(today), "neededTo", "The end date cannot be in the past.")
                .check(from == null || to == null || !to.isBefore(from), "neededTo",
                        "The end date must be on or after the start date.")
                .check(to == null || !to.isAfter(today.plusDays(MAX_DAYS_AHEAD)), "neededTo",
                        "Plan at most a year ahead.")
                .maxLength("note", note, NOTE_MAX, "Note")
                .throwIfInvalid();
        String cleanNote = note == null || note.isBlank() ? null : note.trim();
        return new CropRequirement(null, centreId, cropId, quantity, from, to, cleanNote, RequirementStatus.OPEN, 0,
                createdBy, now, null, null);
    }

    public CropRequirement notified(int count) {
        return new CropRequirement(id, centreId, cropId, quantity, neededFrom, neededTo, note, status, count,
                createdBy, createdAt, closedBy, closedAt);
    }

    public CropRequirement close(long userId, Instant now) {
        if (status == RequirementStatus.CLOSED) {
            throw new ConflictException("REQUIREMENT_CLOSED", "This requirement is already closed.");
        }
        return new CropRequirement(id, centreId, cropId, quantity, neededFrom, neededTo, note,
                RequirementStatus.CLOSED, farmersNotified, createdBy, createdAt, userId, now);
    }

    /** Open and not yet past its end date. */
    public boolean isCurrent(LocalDate today) {
        return status == RequirementStatus.OPEN && !neededTo.isBefore(today);
    }
}
