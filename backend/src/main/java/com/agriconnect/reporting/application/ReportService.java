package com.agriconnect.reporting.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.reporting.domain.CsvWriter;
import com.agriconnect.reporting.domain.XlsxWriter;
import java.nio.charset.StandardCharsets;
import com.agriconnect.reporting.domain.ReportFilter;
import com.agriconnect.reporting.domain.ReportQueries;
import com.agriconnect.reporting.domain.ReportType;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-11.5 reports with filters and CSV export. Admins may report on every centre; a centre manager only on a centre
 * they manage. An export is capped at {@link #MAX_EXPORT_ROWS} rows and is recorded in the audit log.
 */
@Service
public class ReportService {

    /** Lets Excel recognise a CSV file as UTF-8. */
    private static final String CSV_BOM = "\uFEFF";

    public static final int MAX_EXPORT_ROWS = 10_000;
    static final int DEFAULT_DAYS = 30;
    static final int MAX_DAYS = 366;
    private static final Map<ReportType, Set<String>> STATUSES = Map.of(
            ReportType.BOOKINGS, Set.of("CONFIRMED", "CANCELLED", "CHECKED_IN", "NO_SHOW", "INSPECTED", "COMPLETED"),
            ReportType.PROCUREMENTS, Set.of("PENDING_APPROVAL", "APPROVED", "REJECTED"),
            ReportType.PAYMENTS, Set.of("PENDING", "PROCESSING", "COMPLETED", "FAILED", "ON_HOLD"));

    private final ReportQueries queries;
    private final CentreAccessPolicy access;
    private final AuditRecorder audit;
    private final Clock clock;

    public ReportService(ReportQueries queries, CentreAccessPolicy access, AuditRecorder audit, Clock clock) {
        this.queries = queries;
        this.access = access;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> report(AuthenticatedUser user, String slug, ReportFilter filter,
                                            PageRequest pageRequest) {
        ReportType type = type(slug);
        return queries.report(type, checked(user, type, filter), pageRequest);
    }

    @Transactional
    public Export export(AuthenticatedUser user, String slug, ReportFilter filter, String format) {
        boolean csvFormat = "csv".equalsIgnoreCase(format);
        if (format != null && !csvFormat && !"xlsx".equalsIgnoreCase(format)) {
            throw ValidationException.single("format", "Choose xlsx or csv.");
        }
        ReportType type = type(slug);
        ReportFilter checkedFilter = checked(user, type, filter);
        List<Map<String, Object>> rows = queries.reportRows(type, checkedFilter, MAX_EXPORT_ROWS + 1);
        boolean truncated = rows.size() > MAX_EXPORT_ROWS;
        if (truncated) {
            rows = rows.subList(0, MAX_EXPORT_ROWS);
        }
        List<List<Object>> values = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            values.add(type.columns().stream().map(c -> row.get(c.key())).toList());
        }
        List<String> header = type.columns().stream().map(ReportType.Column::label).toList();
        byte[] content = csvFormat
                ? (CSV_BOM + CsvWriter.write(header, values)).getBytes(StandardCharsets.UTF_8)
                : XlsxWriter.write(type.title(), header, values);
        audit.record(AuditEntry.of(user.userId(), "REPORT_EXPORTED", "Report", type.slug())
                .withChange(null, Map.of("from", checkedFilter.from().toString(), "to", checkedFilter.to().toString(),
                        "centreId", String.valueOf(checkedFilter.centreId()), "rows", rows.size(),
                        "format", csvFormat ? "csv" : "xlsx")));
        String name = "agriconnect-" + type.slug() + "-" + checkedFilter.from() + "-to-" + checkedFilter.to()
                + (csvFormat ? ".csv" : ".xlsx");
        return new Export(name, content, csvFormat ? "text/csv;charset=UTF-8" : XlsxWriter.CONTENT_TYPE, rows.size(),
                truncated);
    }

    public List<ReportType.Column> columns(String slug) {
        return type(slug).columns();
    }

    private static ReportType type(String slug) {
        return ReportType.fromSlug(slug).orElseThrow(() -> new NotFoundException("Report", slug));
    }

    ReportFilter checked(AuthenticatedUser user, ReportType type, ReportFilter filter) {
        if (filter.centreId() == null) {
            if (!user.isAdmin()) {
                throw ValidationException.single("centreId", "Choose a centre.");
            }
        } else {
            access.requireView(user, filter.centreId());
            if (!access.permissions(user, filter.centreId()).canManage()) {
                throw new ForbiddenException("Reports are for centre managers and admins.");
            }
        }
        LocalDate to = filter.to() == null ? LocalDate.now(clock) : filter.to();
        LocalDate from = filter.from() == null ? to.minusDays(DEFAULT_DAYS) : filter.from();
        if (from.isAfter(to)) {
            throw ValidationException.single("from", "The start date must be on or before the end date.");
        }
        if (ChronoUnit.DAYS.between(from, to) > MAX_DAYS) {
            throw ValidationException.single("from", "Choose a range of up to " + MAX_DAYS + " days.");
        }
        String status = filter.status() == null || filter.status().isBlank() ? null : filter.status().trim();
        if (status != null && !STATUSES.get(type).contains(status)) {
            throw ValidationException.single("status", "Unknown status for this report.");
        }
        return new ReportFilter(from, to, filter.centreId(), filter.cropId(), status);
    }

    public record Export(String fileName, byte[] content, String contentType, int rows, boolean truncated) {
    }
}
