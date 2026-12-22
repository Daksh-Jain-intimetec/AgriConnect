package com.agriconnect.reporting.domain;

import java.time.LocalDate;

/** FR-11.5 filters. centreId null means every centre (admins only). status is the report's own status name. */
public record ReportFilter(LocalDate from, LocalDate to, Long centreId, Long cropId, String status) {
}
