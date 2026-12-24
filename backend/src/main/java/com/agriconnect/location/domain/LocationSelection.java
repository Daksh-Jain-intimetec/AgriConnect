package com.agriconnect.location.domain;

/** The ids a form submits from the state, district and village picklists. */
public record LocationSelection(Long stateId, Long districtId, Long villageId) {
}
