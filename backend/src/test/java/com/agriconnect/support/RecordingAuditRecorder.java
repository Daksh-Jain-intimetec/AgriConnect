package com.agriconnect.support;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import java.util.ArrayList;
import java.util.List;

public class RecordingAuditRecorder implements AuditRecorder {

    private final List<AuditEntry> entries = new ArrayList<>();

    @Override
    public void record(AuditEntry entry) {
        entries.add(entry);
    }

    public List<String> actions() {
        return entries.stream().map(AuditEntry::action).toList();
    }

    public List<AuditEntry> entries() {
        return List.copyOf(entries);
    }
}
