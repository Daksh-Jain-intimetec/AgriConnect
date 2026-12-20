package com.agriconnect.settings.persistence;

import com.agriconnect.settings.domain.SettingsRepository;
import com.agriconnect.settings.domain.SystemSetting;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSettingsRepository implements SettingsRepository {

    private final SystemSettingJpaRepository jpa;
    private final Clock clock;

    public JpaSettingsRepository(SystemSettingJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    public List<SystemSetting> findAll() {
        return jpa.findAllByOrderByKeyAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<SystemSetting> findByKey(String key) {
        return jpa.findById(key).map(this::toDomain);
    }

    @Override
    public SystemSetting save(SystemSetting setting) {
        SystemSettingEntity entity = jpa.findById(setting.key())
                .orElseThrow(() -> new NotFoundException("Setting", setting.key()));
        entity.setValue(setting.value());
        entity.setUpdatedAt(LocalDateTime.now(clock));
        return toDomain(jpa.save(entity));
    }

    private SystemSetting toDomain(SystemSettingEntity e) {
        return new SystemSetting(e.getKey(), e.getValue(), e.getDescription(),
                e.getUpdatedAt().atZone(clock.getZone()).toInstant());
    }
}
