package com.agriconnect.centre.domain;

/** Filters for the centre master list. A null field means "any". */
public record CentreSearch(String text, String district, Boolean active) {
}
