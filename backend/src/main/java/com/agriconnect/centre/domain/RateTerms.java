package com.agriconnect.centre.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** The editable part of a rate, as entered by an admin or a manager with rate permission. */
public record RateTerms(BigDecimal ratePerUnit, List<Deduction> deductions, LocalDate effectiveFrom,
                        LocalDate effectiveTo, Integer priority) {

    public RateTerms {
        deductions = deductions == null ? List.of() : deductions;
    }
}
