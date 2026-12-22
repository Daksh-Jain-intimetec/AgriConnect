package com.agriconnect.procurement.domain;

/** Filters for procurement lists. Any null field is not filtered on. */
public record ProcurementSearch(Long centreId, Long farmerId, ProcurementStatus status) {
}
