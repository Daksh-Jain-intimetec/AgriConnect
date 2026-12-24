package com.agriconnect.centre.domain;

/** Admin centre list filters. districtId narrows to one district; text matches name, code or address. */
public record CentreSearch(String text, Long districtId, Boolean active) {
}
