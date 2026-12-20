package com.agriconnect.settings.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.settings.domain.SettingsRepository;
import com.agriconnect.settings.domain.SystemSetting;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shared configuration edited by admins. Values are typed and range-checked before they are stored. */
@Service
public class SettingsService {

    private final SettingsRepository settings;
    private final AuditRecorder audit;

    public SettingsService(SettingsRepository settings, AuditRecorder audit) {
        this.settings = settings;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<SystemSetting> list() {
        return settings.findAll();
    }

    @Transactional
    public SystemSetting update(AuthenticatedUser admin, String key, String value) {
        SystemSetting before = settings.findByKey(key).orElseThrow(() -> new NotFoundException("Setting", key));
        SettingDefinition definition = SettingDefinition.forKey(key)
                .orElseThrow(() -> new ConflictException("SETTING_READ_ONLY", "This setting cannot be edited here."));
        SystemSetting saved = settings.save(before.withValue(definition.normalise(value)));
        audit.record(AuditEntry.of(admin.userId(), "SETTING_CHANGED", "SystemSetting", key)
                .withChange(Map.of("value", before.value()), Map.of("value", saved.value())));
        return saved;
    }
}
