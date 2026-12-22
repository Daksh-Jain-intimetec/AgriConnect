package com.agriconnect.reporting.domain;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Read-only queries for dashboards, reports, the audit viewer and system health. */
public interface ReportQueries {

    /** One page of report rows; each row maps column keys to values. */
    Page<Map<String, Object>> report(ReportType type, ReportFilter filter, PageRequest pageRequest);

    /** Up to {@code limit} rows for a CSV export, in the same order as the report. */
    List<Map<String, Object>> reportRows(ReportType type, ReportFilter filter, int limit);

    /** Bookings per status for slots on a day, at one centre or (null) everywhere. */
    Map<String, Long> bookingsByStatus(Long centreId, LocalDate day);

    Map<String, Long> bookingsByStatusForFarmer(long farmerId);

    /** Slots, capacity and reserved quantity per crop on a day at a centre. */
    List<CropCapacity> capacity(long centreId, LocalDate day);

    /** Procurement counts and amounts decided (or still pending) between two dates. */
    ProcurementTotals procurements(Long centreId, LocalDate from, LocalDate to);

    long awaitingProcurement(long centreId);

    Map<String, Long> usersByRole();

    Map<String, Long> usersByStatus();

    Map<String, Long> centresByStatus();

    Map<String, Long> tableCounts();

    String databaseVersion();

    Migration latestMigration();

    Page<AuditRow> auditLog(AuditFilter filter, PageRequest pageRequest);

    record CropCapacity(long cropId, String crop, String unit, long slots, BigDecimal capacity, BigDecimal reserved) {
    }

    record ProcurementTotals(long pending, long approved, long declined, BigDecimal netApproved,
                             List<CropQuantity> approvedByCrop) {
    }

    record CropQuantity(String crop, String unit, BigDecimal quantity) {
    }

    record Migration(String version, String description, Instant installedOn) {
    }

    record AuditFilter(Long actorId, String action, String entityType, String entityId, LocalDate from,
                       LocalDate to) {
    }

    record AuditRow(long id, Long actorId, String actorName, String action, String entityType, String entityId,
                    String beforeValue, String afterValue, String reason, Instant createdAt) {
    }
}
