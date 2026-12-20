package com.agriconnect.crop.domain;

/** Filters for the crop master list. A null field means "any". */
public record CropSearch(String text, Boolean active) {
}
