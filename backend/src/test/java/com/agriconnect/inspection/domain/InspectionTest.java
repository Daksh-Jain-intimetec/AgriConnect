package com.agriconnect.inspection.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.crop.domain.QualityParameter;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InspectionTest {

    private static final Crop WHEAT = new Crop(1L, "WHEAT", "Wheat", CropUnit.QUINTAL, List.of(
            new QualityParameter("moisture", "Moisture", "%", BigDecimal.ZERO, new BigDecimal("40")),
            new QualityParameter("foreignMatter", "Foreign matter", "%", BigDecimal.ZERO, new BigDecimal("20"))), true);

    private static InspectionInput input(String actual, String accepted, InspectionDecision decision, String remarks,
                                         Map<String, BigDecimal> observations) {
        return new InspectionInput(new BigDecimal(actual), new BigDecimal(accepted), observations, "FAQ", decision, remarks);
    }

    private static Map<String, BigDecimal> ok() {
        return Map.of("moisture", new BigDecimal("12.5"), "foreignMatter", new BigDecimal("0.8"));
    }

    @Test
    void acceptedInspectionKeepsObservationsAndMoisture() {
        var inspection = Inspection.record(5, 1, WHEAT, input("48.50", "48.50", InspectionDecision.ACCEPTED, null, ok()),
                3, Instant.EPOCH);

        assertEquals(new BigDecimal("12.5"), inspection.moisturePercent());
        assertEquals(2, inspection.observations().size());
    }

    @Test
    void decisionMustMatchQuantities() {
        assertFields(input("50", "40", InspectionDecision.ACCEPTED, null, ok()), "acceptedQuantity");
        assertFields(input("50", "50", InspectionDecision.PARTIALLY_ACCEPTED, "Some wet bags", ok()), "acceptedQuantity");
        assertFields(input("50", "5", InspectionDecision.REJECTED, "Too wet", ok()), "acceptedQuantity");
        assertFields(input("50", "60", InspectionDecision.ACCEPTED, null, ok()), "acceptedQuantity");
    }

    @Test
    void remarksAreNeededUnlessFullyAccepted() {
        assertFields(input("50", "0", InspectionDecision.REJECTED, " ", ok()), "remarks");
    }

    @Test
    void observationsMustBeConfiguredAndInRange() {
        assertFields(input("50", "50", InspectionDecision.ACCEPTED, null,
                Map.of("moisture", new BigDecimal("41"), "colour", BigDecimal.ONE)),
                "observations.moisture", "observations.foreignMatter", "observations.colour");
    }

    private static void assertFields(InspectionInput input, String... fields) {
        var ex = assertThrows(ValidationException.class, () -> Inspection.record(5, 1, WHEAT, input, 3, Instant.EPOCH));
        var actual = ex.fieldErrors().stream().map(e -> e.field()).toList();
        for (String field : fields) {
            assertTrue(actual.contains(field), "expected " + field + " in " + actual);
        }
    }
}
