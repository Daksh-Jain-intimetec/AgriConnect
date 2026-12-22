package com.agriconnect.payment.domain;

/** Filters for payment lists. Any null field is not filtered on. */
public record PaymentSearch(Long centreId, Long farmerId, PaymentStatus status) {
}
