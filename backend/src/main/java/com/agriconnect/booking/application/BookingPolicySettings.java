package com.agriconnect.booking.application;

import com.agriconnect.booking.domain.CancellationPolicy;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.settings.domain.SettingsRepository;
import com.agriconnect.settings.domain.SystemSetting;
import org.springframework.stereotype.Component;

/** Reads booking rules from the admin-editable shared settings, so changes apply without a restart. */
@Component
public class BookingPolicySettings {

    static final int DEFAULT_CUTOFF_HOURS = 12;

    private final SettingsRepository settings;

    public BookingPolicySettings(SettingsRepository settings) {
        this.settings = settings;
    }

    public CancellationPolicy cancellationPolicy() {
        int hours = settings.findByKey(SettingDefinition.CANCELLATION_CUTOFF_HOURS.key())
                .map(SystemSetting::value)
                .map(BookingPolicySettings::parse)
                .orElse(DEFAULT_CUTOFF_HOURS);
        return new CancellationPolicy(hours);
    }

    private static int parse(String value) {
        try {
            return Math.max(0, Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return DEFAULT_CUTOFF_HOURS;
        }
    }
}
