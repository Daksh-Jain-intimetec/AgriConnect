package com.agriconnect.audit.domain;

import java.util.Map;

/**
 * One business-critical change. before/after must never contain passwords, tokens or bank details.
 *
 * @param actorId null when the change was made by a scheduled system job
 */
public record AuditEntry(Long actorId, String action, String entityType, String entityId,
                         Map<String, Object> before, Map<String, Object> after, String reason) {

    public static AuditEntry of(Long actorId, String action, String entityType, Object entityId) {
        return new AuditEntry(actorId, action, entityType, String.valueOf(entityId), null, null, null);
    }

    public AuditEntry withChange(Map<String, Object> beforeValue, Map<String, Object> afterValue) {
        return new AuditEntry(actorId, action, entityType, entityId, beforeValue, afterValue, reason);
    }

    public AuditEntry withReason(String why) {
        return new AuditEntry(actorId, action, entityType, entityId, before, after, why);
    }
}
