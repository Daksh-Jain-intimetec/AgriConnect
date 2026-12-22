package com.agriconnect.advisor.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WilsonBoundTest {

    @Test
    void noSamplesGivesZero() {
        assertEquals(0.0, WilsonBound.lowerBound(0, 0));
    }

    @Test
    void smallSamplesArePulledFarBelowTheRawRate() {
        // 3 of 3 accepted is 100% raw, but the 95% lower bound is only about 44%.
        assertEquals(0.4385, WilsonBound.lowerBound(3, 3), 0.0005);
    }

    @Test
    void largeSamplesApproachTheRawRate() {
        // 900 of 1000 accepted: the bound sits just under 90%.
        assertEquals(0.8798, WilsonBound.lowerBound(900, 1000), 0.0005);
    }

    @Test
    void moreEvidenceRaisesTheBoundForTheSameRate() {
        assertTrue(WilsonBound.lowerBound(8, 10) < WilsonBound.lowerBound(80, 100));
        assertTrue(WilsonBound.lowerBound(80, 100) < WilsonBound.lowerBound(800, 1000));
    }

    @Test
    void rejectsImpossibleCounts() {
        assertThrows(IllegalArgumentException.class, () -> WilsonBound.lowerBound(5, 4));
        assertThrows(IllegalArgumentException.class, () -> WilsonBound.lowerBound(-1, 4));
    }
}
