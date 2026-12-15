package com.agriconnect.audit.persistence;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Writes audit entries in the caller's transaction, so an audit row exists only if the change committed. */
@Component
public class JpaAuditRecorder implements AuditRecorder {

    private final AuditLogJpaRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public JpaAuditRecorder(AuditLogJpaRepository repository, ObjectMapper objectMapper, Clock clock) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void record(AuditEntry entry) {
        repository.save(new AuditLogEntity(entry.actorId(), entry.action(), entry.entityType(), entry.entityId(),
                toJson(entry.before()), toJson(entry.after()), entry.reason(), LocalDateTime.now(clock)));
    }

    private String toJson(Map<String, Object> values) {
        if (values == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Audit value could not be serialised", e);
        }
    }
}
