package com.agriconnect.audit.domain;

public interface AuditRecorder {

    void record(AuditEntry entry);
}
