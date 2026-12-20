package com.agriconnect.settings.domain;

import java.util.List;
import java.util.Optional;

public interface SettingsRepository {

    List<SystemSetting> findAll();

    Optional<SystemSetting> findByKey(String key);

    SystemSetting save(SystemSetting setting);
}
