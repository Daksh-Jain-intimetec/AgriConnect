package com.agriconnect.advisor.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class AiGateStatusTest {

    private static final Instant NOW = Instant.parse("2026-12-09T19:00:00Z");

    @Test
    void opensAtExactlyTheThreshold() {
        var gate = AiGateStatus.notCounted(1, 1000);
        assertFalse(gate.counted(999, 1000, NOW).isOpen());
        var open = gate.counted(1000, 1000, NOW);
        assertTrue(open.isOpen());
        assertEquals(NOW, open.enabledAt());
    }

    @Test
    void onceOpenItStaysOpenEvenIfTheThresholdRises() {
        var open = AiGateStatus.notCounted(1, 1000).counted(1000, 1000, NOW);
        var later = open.counted(1000, 2000, NOW.plusSeconds(86_400));
        assertTrue(later.isOpen());
        assertEquals(NOW, later.enabledAt());
    }

    @Test
    void anAdminCanSwitchItOffAndBackOn() {
        var open = AiGateStatus.notCounted(1, 1000).counted(1200, 1000, NOW);
        assertFalse(open.withAdminDisabled(true).isOpen());
        assertTrue(open.withAdminDisabled(true).withAdminDisabled(false).isOpen());
    }

    @Test
    void progressLabelForComingSoon() {
        assertEquals("412 / 1000 completed bookings",
                AiGateStatus.notCounted(1, 1000).counted(412, 1000, NOW).progressLabel());
    }
}
