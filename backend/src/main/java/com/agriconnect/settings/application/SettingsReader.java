package com.agriconnect.settings.application;

import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.settings.domain.SettingsRepository;
import com.agriconnect.settings.domain.SystemSetting;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Reads typed values from the admin-editable settings on every use, so a change applies without a restart.
 * The fallback is used only if a stored value is missing or unreadable.
 */
@Component
public class SettingsReader {

    private final SettingsRepository settings;

    public SettingsReader(SettingsRepository settings) {
        this.settings = settings;
    }

    public int integer(SettingDefinition definition, int fallback) {
        return raw(definition).map(value -> {
            try {
                long number = Long.parseLong(value.trim());
                return number < definition.min() || number > definition.max() ? fallback : (int) number;
            } catch (NumberFormatException e) {
                return fallback;
            }
        }).orElse(fallback);
    }

    public boolean flag(SettingDefinition definition, boolean fallback) {
        return raw(definition).map(value -> value.trim().toLowerCase(Locale.ROOT))
                .map(value -> value.equals("true") || (!value.equals("false") && fallback))
                .orElse(fallback);
    }

    private Optional<String> raw(SettingDefinition definition) {
        return settings.findByKey(definition.key()).map(SystemSetting::value);
    }
}
