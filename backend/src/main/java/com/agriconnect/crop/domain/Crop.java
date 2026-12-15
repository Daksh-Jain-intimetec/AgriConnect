package com.agriconnect.crop.domain;

/** A crop in the master catalogue. The full editable master (quality parameters, rates) arrives in Phase 3. */
public record Crop(long id, String code, String name, String unit, boolean active) {
}
