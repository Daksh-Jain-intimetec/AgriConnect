package com.agriconnect.settings.web;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.settings.application.SettingsService;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.settings.domain.SystemSetting;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings")
public class SettingsAdminController {

    private final SettingsService service;
    private final CurrentUserProvider currentUser;

    public SettingsAdminController(SettingsService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<SettingView> list() {
        currentUser.requireRole(Role.ADMIN);
        return service.list().stream().map(SettingView::from).toList();
    }

    /** The key contains dots, so it is matched with a regex to stop Spring treating ".enabled" as an extension. */
    @PutMapping("/{key:.+}")
    public SettingView update(@PathVariable String key, @RequestBody UpdateRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return SettingView.from(service.update(admin, key, request.value()));
    }

    public record UpdateRequest(String value) {
    }

    public record SettingView(String key, String value, String description, Instant updatedAt, boolean editable,
                              String type, Long min, Long max, String unit) {
        static SettingView from(SystemSetting s) {
            return SettingDefinition.forKey(s.key())
                    .map(d -> new SettingView(s.key(), s.value(), s.description(), s.updatedAt(), true, d.type().name(),
                            d.type() == SettingDefinition.Type.INTEGER ? d.min() : null,
                            d.type() == SettingDefinition.Type.INTEGER ? d.max() : null, d.unit()))
                    .orElseGet(() -> new SettingView(s.key(), s.value(), s.description(), s.updatedAt(), false,
                            "TEXT", null, null, null));
        }
    }
}
