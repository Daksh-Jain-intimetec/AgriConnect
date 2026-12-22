package com.agriconnect.advisor.application;

import com.agriconnect.advisor.domain.AcceptanceBand;
import com.agriconnect.advisor.domain.AdvisorQueries;
import com.agriconnect.advisor.domain.AdvisorQueries.AccuracyRow;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-13.11: predicted bands against actual inspection decisions, so people can tune thresholds. A Likely band is
 * a hit when the produce was accepted or partly accepted; an Unlikely band is a hit when it was rejected.
 * Uncertain predictions are shown but not scored.
 */
@Service
public class AccuracyReportService {

    static final int DEFAULT_DAYS = 90;
    static final int MAX_DAYS = 366;
    private static final String REJECTED = "REJECTED";

    private final AdvisorQueries queries;
    private final CentreAccessPolicy access;
    private final Clock clock;

    public AccuracyReportService(AdvisorQueries queries, CentreAccessPolicy access, Clock clock) {
        this.queries = queries;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AccuracyReport report(AuthenticatedUser user, Long centreId, LocalDate from, LocalDate to) {
        if (centreId == null && !user.isAdmin()) {
            throw ValidationException.single("centreId", "Choose a centre.");
        }
        if (centreId != null) {
            access.requireView(user, centreId);
            if (!user.isAdmin() && !access.permissions(user, centreId).canManage()) {
                throw new ForbiddenException("The accuracy report is for centre managers and admins.");
            }
        }
        LocalDate end = to == null ? LocalDate.now(clock) : to;
        LocalDate start = from == null ? end.minusDays(DEFAULT_DAYS) : from;
        if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) > MAX_DAYS) {
            throw ValidationException.single("from", "Choose a range of up to " + MAX_DAYS + " days.");
        }
        List<AccuracyRow> rows = queries.accuracy(centreId, start, end);
        Map<Integer, List<AccuracyRow>> byVersion = new TreeMap<>();
        rows.forEach(r -> byVersion.computeIfAbsent(r.ruleSetVersion(), k -> new ArrayList<>()).add(r));
        List<VersionAccuracy> versions = byVersion.entrySet().stream()
                .map(e -> summarise(e.getKey(), e.getValue())).toList();
        return new AccuracyReport(start, end, centreId, summarise(null, rows), versions);
    }

    static VersionAccuracy summarise(Integer version, List<AccuracyRow> rows) {
        Map<AcceptanceBand, Map<String, Long>> matrix = new EnumMap<>(AcceptanceBand.class);
        for (AcceptanceBand band : AcceptanceBand.values()) {
            Map<String, Long> decisions = new LinkedHashMap<>();
            decisions.put("ACCEPTED", 0L);
            decisions.put("PARTIALLY_ACCEPTED", 0L);
            decisions.put(REJECTED, 0L);
            matrix.put(band, decisions);
        }
        long hits = 0;
        long scored = 0;
        long total = 0;
        for (AccuracyRow row : rows) {
            matrix.get(row.predicted()).merge(row.decision(), row.count(), Long::sum);
            total += row.count();
            if (row.predicted() == AcceptanceBand.UNCERTAIN) {
                continue;
            }
            scored += row.count();
            boolean rejected = REJECTED.equals(row.decision());
            if ((row.predicted() == AcceptanceBand.LIKELY) != rejected) {
                hits += row.count();
            }
        }
        BigDecimal accuracy = scored == 0 ? null
                : BigDecimal.valueOf(hits).divide(BigDecimal.valueOf(scored), 4, RoundingMode.HALF_UP);
        return new VersionAccuracy(version, total, scored, hits, accuracy, matrix);
    }

    public record AccuracyReport(LocalDate from, LocalDate to, Long centreId, VersionAccuracy overall,
                                 List<VersionAccuracy> byRuleSetVersion) {
    }

    /** accuracy is null when there were no Likely or Unlikely predictions to score. */
    public record VersionAccuracy(Integer ruleSetVersion, long assessments, long scored, long hits, BigDecimal accuracy,
                                  Map<AcceptanceBand, Map<String, Long>> matrix) {
    }
}
