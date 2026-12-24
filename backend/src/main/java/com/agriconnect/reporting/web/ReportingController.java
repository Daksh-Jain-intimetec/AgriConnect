package com.agriconnect.reporting.web;

import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.reporting.application.AdminInsightService;
import com.agriconnect.reporting.application.AdminInsightService.Health;
import com.agriconnect.reporting.application.DashboardService;
import com.agriconnect.reporting.application.DashboardService.AdminDashboard;
import com.agriconnect.reporting.application.DashboardService.CentreDashboard;
import com.agriconnect.reporting.application.DashboardService.FarmerDashboard;
import com.agriconnect.reporting.application.ReportService;
import com.agriconnect.reporting.domain.ReportFilter;
import com.agriconnect.reporting.domain.ReportQueries.AuditFilter;
import com.agriconnect.reporting.domain.ReportQueries.AuditRow;
import com.agriconnect.reporting.domain.ReportType;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.web.PageResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Dashboards, reports with Excel (or CSV) export, the audit log viewer and system health. */
@RestController
public class ReportingController {

    /** Byte order mark so Excel opens the UTF-8 file with the rupee sign and Indian names intact. */

    private final DashboardService dashboards;
    private final ReportService reports;
    private final AdminInsightService insights;
    private final CurrentUserProvider currentUser;

    public ReportingController(DashboardService dashboards, ReportService reports, AdminInsightService insights,
                               CurrentUserProvider currentUser) {
        this.dashboards = dashboards;
        this.reports = reports;
        this.insights = insights;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/dashboard/farmer")
    public FarmerDashboard farmer() {
        return dashboards.farmer(currentUser.current());
    }

    @GetMapping("/api/dashboard/centre")
    public CentreDashboard centre(@RequestParam(required = false) Long centreId) {
        if (centreId == null) {
            throw ValidationException.single("centreId", "Choose a centre.");
        }
        return dashboards.centre(currentUser.current(), centreId);
    }

    @GetMapping("/api/dashboard/admin")
    public AdminDashboard admin() {
        return dashboards.admin(currentUser.current());
    }

    @GetMapping("/api/reports/{type}")
    public ReportPage report(@PathVariable String type,
                             @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                             @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to,
                             @RequestParam(required = false) Long centreId, @RequestParam(required = false) Long cropId,
                             @RequestParam(required = false) String status, @RequestParam(required = false) Integer page,
                             @RequestParam(required = false) Integer size) {
        var result = reports.report(currentUser.current(), type, new ReportFilter(from, to, centreId, cropId, status),
                PageRequest.of(page, size));
        return new ReportPage(reports.columns(type), PageResponse.from(result));
    }

    @GetMapping("/api/reports/{type}/export")
    public ResponseEntity<byte[]> export(@PathVariable String type,
                                         @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to,
                                         @RequestParam(required = false) Long centreId,
                                         @RequestParam(required = false) Long cropId,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) String format) {
        var export = reports.export(currentUser.current(), type, new ReportFilter(from, to, centreId, cropId, status),
                format);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(export.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.fileName()).build().toString())
                .header("X-Report-Rows", String.valueOf(export.rows()))
                .header("X-Report-Truncated", String.valueOf(export.truncated()))
                .header("X-Content-Type-Options", "nosniff")
                .body(export.content());
    }

    @GetMapping("/api/admin/audit-log")
    public PageResponse<AuditRow> auditLog(@RequestParam(required = false) Long actorId,
                                           @RequestParam(required = false) String action,
                                           @RequestParam(required = false) String entityType,
                                           @RequestParam(required = false) String entityId,
                                           @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate from,
                                           @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate to,
                                           @RequestParam(required = false) Integer page,
                                           @RequestParam(required = false) Integer size) {
        return PageResponse.from(insights.auditLog(currentUser.current(),
                new AuditFilter(actorId, action, entityType, entityId, from, to), PageRequest.of(page, size)));
    }

    @GetMapping("/api/admin/health")
    public Health health() {
        return insights.health(currentUser.current());
    }

    public record ReportPage(List<ReportType.Column> columns, PageResponse<Map<String, Object>> rows) {
    }
}
