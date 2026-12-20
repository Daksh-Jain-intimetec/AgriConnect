package com.agriconnect.settings.domain;

import java.time.Instant;

public record SystemSetting(String key, String value, String description, Instant updatedAt) {

    public SystemSetting withValue(String newValue) {
        return new SystemSetting(key, newValue, description, updatedAt);
    }
}
