package com.agriconnect.reporting.application;

import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.reporting.domain.ReportQueries;
import com.agriconnect.reporting.domain.ReportQueries.AuditFilter;
import com.agriconnect.reporting.domain.ReportQueries.AuditRow;
import com.agriconnect.reporting.domain.ReportQueries.Migration;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import java.lang.management.ManagementFactory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-14.4 audit log viewer and FR-14.6 system health, both for admins only. */
@Service
public class AdminInsightService {

    private final ReportQueries queries;
    private final Clock clock;

    public AdminInsightService(ReportQueries queries, Clock clock) {
        this.queries = queries;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<AuditRow> auditLog(AuthenticatedUser user, AuditFilter filter, PageRequest pageRequest) {
        requireAdmin(user);
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw ValidationException.single("from", "The start date must be on or before the end date.");
        }
        return queries.auditLog(filter, pageRequest);
    }

    @Transactional(readOnly = true)
    public Health health(AuthenticatedUser user) {
        requireAdmin(user);
        long started = System.nanoTime();
        String version = queries.databaseVersion();
        long dbMillis = Duration.ofNanos(System.nanoTime() - started).toMillis();
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        return new Health("UP", Instant.now(clock), Duration.ofMillis(ManagementFactory.getRuntimeMXBean().getUptime())
                .toSeconds(), Runtime.version().toString(), version, dbMillis, queries.latestMigration(),
                usedMb, rt.maxMemory() / (1024 * 1024), queries.tableCounts());
    }

    private static void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("This page is for admins.");
        }
    }

    public record Health(String status, Instant time, long uptimeSeconds, String javaVersion, String databaseVersion,
                         long databaseResponseMillis, Migration latestMigration, long memoryUsedMb, long memoryMaxMb,
                         Map<String, Long> rows) {
    }
}
