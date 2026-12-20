package com.agriconnect.settings.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.shared.domain.ValidationException;
import org.junit.jupiter.api.Test;

class SettingDefinitionTest {

    @Test
    void integersAreRangeChecked() {
        var cutoff = SettingDefinition.CANCELLATION_CUTOFF_HOURS;
        assertEquals("24", cutoff.normalise(" 24 "));
        assertThrows(ValidationException.class, () -> cutoff.normalise("200"));
        assertThrows(ValidationException.class, () -> cutoff.normalise("twelve"));
    }

    @Test
    void booleansAcceptOnlyTrueOrFalse() {
        var flag = SettingDefinition.FARMER_VERIFICATION_ENABLED;
        assertEquals("false", flag.normalise("FALSE"));
        assertThrows(ValidationException.class, () -> flag.normalise("yes"));
    }
}
