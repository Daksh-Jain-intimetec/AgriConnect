package com.agriconnect.support;

import com.agriconnect.settings.domain.SettingsRepository;
import com.agriconnect.settings.domain.SystemSetting;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemorySettingsRepository implements SettingsRepository {

    private final Map<String, SystemSetting> store = new LinkedHashMap<>();

    public InMemorySettingsRepository with(String key, String value) {
        store.put(key, new SystemSetting(key, value, key, Instant.EPOCH));
        return this;
    }

    @Override
    public List<SystemSetting> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public Optional<SystemSetting> findByKey(String key) {
        return Optional.ofNullable(store.get(key));
    }

    @Override
    public SystemSetting save(SystemSetting setting) {
        store.put(setting.key(), setting);
        return setting;
    }
}
