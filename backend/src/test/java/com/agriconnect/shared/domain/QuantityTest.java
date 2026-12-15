package com.agriconnect.shared.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuantityTest {

    @Test
    void aNegativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Quantity.of("-0.01"));
    }

    @Test
    void subtractionThatWouldGoBelowZeroIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Quantity.of("5").minus(Quantity.of("5.01")));
    }

    @Test
    void quantitiesCompareByValueRegardlessOfScale() {
        assertEquals(Quantity.of("12.5"), Quantity.of("12.50"));
        assertTrue(Quantity.of("12.51").isGreaterThan(Quantity.of("12.5")));
    }
}
