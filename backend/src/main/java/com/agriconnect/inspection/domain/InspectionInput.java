package com.agriconnect.inspection.domain;

import java.math.BigDecimal;
import java.util.Map;

/** What an officer enters on the inspection form. */
public record InspectionInput(BigDecimal actualQuantity, BigDecimal acceptedQuantity,
                              Map<String, BigDecimal> observations, String grade, InspectionDecision decision,
                              String remarks) {

    public InspectionInput {
        observations = observations == null ? Map.of() : new java.util.LinkedHashMap<>(observations);
    }
}
