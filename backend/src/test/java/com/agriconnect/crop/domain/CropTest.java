package com.agriconnect.crop.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.FieldError;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CropTest {

    private static QualityParameter moisture() {
        return new QualityParameter("moisture", "Moisture", "%", BigDecimal.ZERO, new BigDecimal("30"));
    }

    @Test
    void createNormalisesCodeAndTrimsText() {
        Crop crop = Crop.create(" ragi ", " Ragi ", CropUnit.QUINTAL, List.of(moisture()));

        assertEquals("RAGI", crop.code());
        assertEquals("Ragi", crop.name());
        assertTrue(crop.active());
        assertEquals(1, crop.qualityParameters().size());
    }

    @Test
    void reportsEveryProblemAtOnce() {
        var badParam = new QualityParameter("Moisture %", "", null, new BigDecimal("10"), new BigDecimal("5"));
        var ex = assertThrows(ValidationException.class,
                () -> Crop.create("1x", "", null, List.of(badParam, moisture(), moisture())));

        List<String> fields = ex.fieldErrors().stream().map(FieldError::field).toList();
        assertTrue(fields.containsAll(List.of("code", "unit", "name", "qualityParameters[0].name",
                "qualityParameters[0].label", "qualityParameters[0].max", "qualityParameters[2].name")), fields::toString);
    }

    @Test
    void editKeepsCodeAndUnit() {
        Crop crop = new Crop(5L, "WHEAT", "Wheat", CropUnit.QUINTAL, List.of(), true);

        Crop edited = crop.withDetails("Durum wheat", List.of(moisture()));

        assertEquals("WHEAT", edited.code());
        assertEquals(CropUnit.QUINTAL, edited.unit());
        assertEquals("Durum wheat", edited.name());
    }

    @Test
    void deactivationIsRecordedNotRepeated() {
        Crop crop = new Crop(5L, "WHEAT", "Wheat", CropUnit.QUINTAL, List.of(), true);

        Crop inactive = crop.deactivate();

        assertFalse(inactive.active());
        assertThrows(ConflictException.class, inactive::deactivate);
    }
}
