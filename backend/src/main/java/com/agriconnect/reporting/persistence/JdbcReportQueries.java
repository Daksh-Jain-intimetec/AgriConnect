package com.agriconnect.reporting.persistence;

import com.agriconnect.reporting.domain.ReportFilter;
import com.agriconnect.reporting.domain.ReportQueries;
import com.agriconnect.reporting.domain.ReportType;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Plain SQL for read-only summaries and reports, so each screen is one or two indexed queries. Every filter value
 * is a bound parameter; only fixed SQL fragments from this class are concatenated.
 */
@Repository
public class JdbcReportQueries implements ReportQueries {

    private static final String BOOKINGS_FROM = """
             FROM bookings b
             JOIN procurement_slots s ON s.id = b.slot_id
             JOIN procurement_centres c ON c.id = b.centre_id
             JOIN crops cr ON cr.id = b.crop_id
             JOIN farmer_profiles fp ON fp.id = b.farmer_id
             JOIN users u ON u.id = fp.user_id
            WHERE b.slot_date BETWEEN :from AND :to
              AND (:centreId IS NULL OR b.centre_id = :centreId)
              AND (:cropId IS NULL OR b.crop_id = :cropId)
              AND (:status IS NULL OR b.status = :status)""";
    private static final String BOOKINGS_SELECT = """
            SELECT b.reference, b.slot_date, CONCAT(TIME_FORMAT(s.start_time, '%H:%i'), '-',
                   TIME_FORMAT(s.end_time, '%H:%i')) AS slot_time, c.code AS centre, cr.name AS crop,
                   u.full_name AS farmer, b.declared_qty, cr.unit, b.status, b.created_at""";
    private static final String BOOKINGS_ORDER = " ORDER BY b.slot_date DESC, s.start_time DESC, b.id DESC";

    private static final String PROCUREMENTS_FROM = """
             FROM procurements p
             JOIN bookings b ON b.id = p.booking_id
             JOIN procurement_centres c ON c.id = p.centre_id
             JOIN crops cr ON cr.id = p.crop_id
             JOIN farmer_profiles fp ON fp.id = p.farmer_id
             JOIN users u ON u.id = fp.user_id
            WHERE p.procurement_date BETWEEN :from AND :to
              AND (:centreId IS NULL OR p.centre_id = :centreId)
              AND (:cropId IS NULL OR p.crop_id = :cropId)
              AND (:status IS NULL OR p.status = :status)""";
    private static final String PROCUREMENTS_SELECT = """
            SELECT b.reference AS booking_reference, p.procurement_date, c.code AS centre, cr.name AS crop,
                   u.full_name AS farmer, p.accepted_qty, p.approved_qty, p.rate_per_unit, p.gross_amount,
                   p.deduction_amount, p.net_amount, p.status, p.approved_at""";
    private static final String PROCUREMENTS_ORDER = " ORDER BY p.procurement_date DESC, p.id DESC";

    private static final String PAYMENTS_FROM = """
             FROM payments pay
             JOIN procurements p ON p.id = pay.procurement_id
             JOIN bookings b ON b.id = p.booking_id
             JOIN procurement_centres c ON c.id = pay.centre_id
             JOIN farmer_profiles fp ON fp.id = pay.farmer_id
             JOIN users u ON u.id = fp.user_id
            WHERE pay.created_at >= :fromTime AND pay.created_at < :toTime
              AND (:centreId IS NULL OR pay.centre_id = :centreId)
              AND (:cropId IS NULL OR p.crop_id = :cropId)
              AND (:status IS NULL OR pay.status = :status)""";
    private static final String PAYMENTS_SELECT = """
            SELECT pay.reference, b.reference AS booking_reference, c.code AS centre, u.full_name AS farmer,
                   pay.amount, pay.status, pay.attempt_count, pay.transaction_ref, pay.created_at, pay.updated_at,
                   pay.completed_at""";
    private static final String PAYMENTS_ORDER = " ORDER BY pay.created_at DESC, pay.id DESC";

    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    public JdbcReportQueries(NamedParameterJdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    public Page<Map<String, Object>> report(ReportType type, ReportFilter filter, PageRequest pageRequest) {
        MapSqlParameterSource params = params(filter)
                .addValue("limit", pageRequest.size())
                .addValue("offset", (long) pageRequest.page() * pageRequest.size());
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + from(type), params, Long.class);
        List<Map<String, Object>> rows = jdbc.query(select(type) + from(type) + order(type)
                + " LIMIT :limit OFFSET :offset", params, (rs, n) -> row(type, rs));
        return new Page<>(rows, pageRequest.page(), pageRequest.size(), total == null ? 0 : total);
    }

    @Override
    public List<Map<String, Object>> reportRows(ReportType type, ReportFilter filter, int limit) {
        MapSqlParameterSource params = params(filter).addValue("limit", limit);
        return jdbc.query(select(type) + from(type) + order(type) + " LIMIT :limit", params, (rs, n) -> row(type, rs));
    }

    @Override
    public Map<String, Long> bookingsByStatus(Long centreId, LocalDate day) {
        return counts("SELECT status AS k, COUNT(*) AS n FROM bookings WHERE slot_date = :day "
                        + "AND (:centreId IS NULL OR centre_id = :centreId) GROUP BY status",
                new MapSqlParameterSource().addValue("day", Date.valueOf(day)).addValue("centreId", centreId));
    }

    @Override
    public Map<String, Long> bookingsByStatusForFarmer(long farmerId) {
        return counts("SELECT status AS k, COUNT(*) AS n FROM bookings WHERE farmer_id = :farmerId GROUP BY status",
                new MapSqlParameterSource("farmerId", farmerId));
    }

    @Override
    public List<CropCapacity> capacity(long centreId, LocalDate day) {
        return jdbc.query("""
                SELECT cr.id, cr.name, cr.unit, COUNT(s.id) AS slots, COALESCE(SUM(s.capacity_qty), 0) AS capacity,
                       COALESCE(SUM(s.reserved_qty), 0) AS reserved
                  FROM procurement_slots s JOIN crops cr ON cr.id = s.crop_id
                 WHERE s.centre_id = :centreId AND s.slot_date = :day AND s.status <> 'INACTIVE'
                 GROUP BY cr.id, cr.name, cr.unit ORDER BY cr.name""",
                new MapSqlParameterSource().addValue("centreId", centreId).addValue("day", Date.valueOf(day)),
                (rs, n) -> new CropCapacity(rs.getLong("id"), rs.getString("name"), rs.getString("unit"),
                        rs.getLong("slots"), rs.getBigDecimal("capacity"), rs.getBigDecimal("reserved")));
    }

    @Override
    public ProcurementTotals procurements(Long centreId, LocalDate from, LocalDate to) {
        var params = new MapSqlParameterSource().addValue("centreId", centreId)
                .addValue("from", Date.valueOf(from)).addValue("to", Date.valueOf(to));
        Map<String, Object> totals = jdbc.queryForMap("""
                SELECT COALESCE(SUM(status = 'PENDING_APPROVAL'), 0) AS pending,
                       COALESCE(SUM(status = 'APPROVED' AND procurement_date BETWEEN :from AND :to), 0) AS approved,
                       COALESCE(SUM(status = 'REJECTED' AND procurement_date BETWEEN :from AND :to), 0) AS declined,
                       COALESCE(SUM(CASE WHEN status = 'APPROVED' AND procurement_date BETWEEN :from AND :to
                                         THEN net_amount END), 0) AS net
                  FROM procurements WHERE (:centreId IS NULL OR centre_id = :centreId)""", params);
        List<CropQuantity> byCrop = jdbc.query("""
                SELECT cr.name, cr.unit, SUM(p.approved_qty) AS qty
                  FROM procurements p JOIN crops cr ON cr.id = p.crop_id
                 WHERE p.status = 'APPROVED' AND p.procurement_date BETWEEN :from AND :to
                   AND (:centreId IS NULL OR p.centre_id = :centreId)
                 GROUP BY cr.name, cr.unit ORDER BY cr.name""", params,
                (rs, n) -> new CropQuantity(rs.getString("name"), rs.getString("unit"), rs.getBigDecimal("qty")));
        return new ProcurementTotals(number(totals.get("pending")), number(totals.get("approved")),
                number(totals.get("declined")), new java.math.BigDecimal(totals.get("net").toString()), byCrop);
    }

    @Override
    public long awaitingProcurement(long centreId) {
        Long n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM bookings b
                  JOIN inspections i ON i.booking_id = b.id
                  LEFT JOIN procurements p ON p.booking_id = b.id
                 WHERE b.centre_id = :centreId AND b.status = 'INSPECTED' AND p.id IS NULL
                   AND i.decision IN ('ACCEPTED', 'PARTIALLY_ACCEPTED')""",
                new MapSqlParameterSource("centreId", centreId), Long.class);
        return n == null ? 0 : n;
    }

    @Override
    public Map<String, Long> usersByRole() {
        return counts("SELECT r.code AS k, COUNT(*) AS n FROM user_roles ur JOIN roles r ON r.id = ur.role_id "
                + "JOIN users u ON u.id = ur.user_id WHERE u.status = 'ACTIVE' GROUP BY r.code", new MapSqlParameterSource());
    }

    @Override
    public Map<String, Long> usersByStatus() {
        return counts("SELECT status AS k, COUNT(*) AS n FROM users GROUP BY status", new MapSqlParameterSource());
    }

    @Override
    public Map<String, Long> centresByStatus() {
        return counts("SELECT IF(active, 'ACTIVE', 'INACTIVE') AS k, COUNT(*) AS n FROM procurement_centres GROUP BY active",
                new MapSqlParameterSource());
    }

    @Override
    public Map<String, Long> tableCounts() {
        return counts("""
                SELECT 'users' AS k, COUNT(*) AS n FROM users
                UNION ALL SELECT 'centres', COUNT(*) FROM procurement_centres
                UNION ALL SELECT 'bookings', COUNT(*) FROM bookings
                UNION ALL SELECT 'inspections', COUNT(*) FROM inspections
                UNION ALL SELECT 'procurements', COUNT(*) FROM procurements
                UNION ALL SELECT 'payments', COUNT(*) FROM payments
                UNION ALL SELECT 'notifications', COUNT(*) FROM notifications
                UNION ALL SELECT 'auditEntries', COUNT(*) FROM audit_logs
                UNION ALL SELECT 'readinessAssessments', COUNT(*) FROM readiness_assessments""",
                new MapSqlParameterSource());
    }

    @Override
    public String databaseVersion() {
        return jdbc.queryForObject("SELECT VERSION()", new MapSqlParameterSource(), String.class);
    }

    @Override
    public Migration latestMigration() {
        List<Migration> rows = jdbc.query("""
                SELECT version, description, installed_on FROM flyway_schema_history
                 WHERE success = 1 ORDER BY installed_rank DESC LIMIT 1""", new MapSqlParameterSource(),
                (rs, n) -> new Migration(rs.getString("version"), rs.getString("description"),
                        instant(rs.getTimestamp("installed_on"))));
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public Page<AuditRow> auditLog(AuditFilter f, PageRequest pageRequest) {
        var params = new MapSqlParameterSource()
                .addValue("actorId", f.actorId()).addValue("action", blankToNull(f.action()))
                .addValue("entityType", blankToNull(f.entityType())).addValue("entityId", blankToNull(f.entityId()))
                .addValue("fromTime", f.from() == null ? null : Timestamp.valueOf(f.from().atStartOfDay()))
                .addValue("toTime", f.to() == null ? null : Timestamp.valueOf(f.to().plusDays(1).atStartOfDay()))
                .addValue("limit", pageRequest.size()).addValue("offset", (long) pageRequest.page() * pageRequest.size());
        String where = """
                 FROM audit_logs a LEFT JOIN users u ON u.id = a.actor_id
                WHERE (:actorId IS NULL OR a.actor_id = :actorId)
                  AND (:action IS NULL OR a.action = :action)
                  AND (:entityType IS NULL OR a.entity_type = :entityType)
                  AND (:entityId IS NULL OR a.entity_id = :entityId)
                  AND (:fromTime IS NULL OR a.occurred_at >= :fromTime)
                  AND (:toTime IS NULL OR a.occurred_at < :toTime)""";
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + where, params, Long.class);
        List<AuditRow> rows = jdbc.query("""
                SELECT a.id, a.actor_id, u.full_name, a.action, a.entity_type, a.entity_id,
                       CAST(a.before_value AS CHAR) AS before_value, CAST(a.after_value AS CHAR) AS after_value,
                       a.reason, a.occurred_at""" + where + " ORDER BY a.occurred_at DESC, a.id DESC LIMIT :limit OFFSET :offset",
                params, (rs, n) -> new AuditRow(rs.getLong("id"), (Long) rs.getObject("actor_id", Long.class),
                        rs.getString("full_name"), rs.getString("action"), rs.getString("entity_type"),
                        rs.getString("entity_id"), rs.getString("before_value"), rs.getString("after_value"),
                        rs.getString("reason"), instant(rs.getTimestamp("occurred_at"))));
        return new Page<>(rows, pageRequest.page(), pageRequest.size(), total == null ? 0 : total);
    }

    private MapSqlParameterSource params(ReportFilter f) {
        return new MapSqlParameterSource()
                .addValue("from", Date.valueOf(f.from())).addValue("to", Date.valueOf(f.to()))
                .addValue("fromTime", Timestamp.valueOf(f.from().atStartOfDay()))
                .addValue("toTime", Timestamp.valueOf(f.to().plusDays(1).atStartOfDay()))
                .addValue("centreId", f.centreId()).addValue("cropId", f.cropId())
                .addValue("status", blankToNull(f.status()));
    }

    private static String select(ReportType type) {
        return switch (type) {
            case BOOKINGS -> BOOKINGS_SELECT;
            case PROCUREMENTS -> PROCUREMENTS_SELECT;
            case PAYMENTS -> PAYMENTS_SELECT;
        };
    }

    private static String from(ReportType type) {
        return switch (type) {
            case BOOKINGS -> BOOKINGS_FROM;
            case PROCUREMENTS -> PROCUREMENTS_FROM;
            case PAYMENTS -> PAYMENTS_FROM;
        };
    }

    private static String order(ReportType type) {
        return switch (type) {
            case BOOKINGS -> BOOKINGS_ORDER;
            case PROCUREMENTS -> PROCUREMENTS_ORDER;
            case PAYMENTS -> PAYMENTS_ORDER;
        };
    }

    private Map<String, Object> row(ReportType type, ResultSet rs) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        switch (type) {
            case BOOKINGS -> {
                row.put("reference", rs.getString("reference"));
                row.put("slotDate", rs.getDate("slot_date").toLocalDate());
                row.put("slotTime", rs.getString("slot_time"));
                row.put("centre", rs.getString("centre"));
                row.put("crop", rs.getString("crop"));
                row.put("farmer", rs.getString("farmer"));
                row.put("quantity", rs.getBigDecimal("declared_qty"));
                row.put("unit", rs.getString("unit"));
                row.put("status", rs.getString("status"));
                row.put("bookedAt", local(rs.getTimestamp("created_at")));
            }
            case PROCUREMENTS -> {
                row.put("bookingReference", rs.getString("booking_reference"));
                row.put("procurementDate", rs.getDate("procurement_date").toLocalDate());
                row.put("centre", rs.getString("centre"));
                row.put("crop", rs.getString("crop"));
                row.put("farmer", rs.getString("farmer"));
                row.put("acceptedQuantity", rs.getBigDecimal("accepted_qty"));
                row.put("approvedQuantity", rs.getBigDecimal("approved_qty"));
                row.put("ratePerUnit", rs.getBigDecimal("rate_per_unit"));
                row.put("gross", rs.getBigDecimal("gross_amount"));
                row.put("deductions", rs.getBigDecimal("deduction_amount"));
                row.put("net", rs.getBigDecimal("net_amount"));
                row.put("status", rs.getString("status"));
                row.put("decidedAt", local(rs.getTimestamp("approved_at")));
            }
            case PAYMENTS -> {
                row.put("reference", rs.getString("reference"));
                row.put("bookingReference", rs.getString("booking_reference"));
                row.put("centre", rs.getString("centre"));
                row.put("farmer", rs.getString("farmer"));
                row.put("amount", rs.getBigDecimal("amount"));
                row.put("status", rs.getString("status"));
                row.put("attempts", rs.getInt("attempt_count"));
                row.put("transactionRef", rs.getString("transaction_ref"));
                row.put("createdAt", local(rs.getTimestamp("created_at")));
                row.put("updatedAt", local(rs.getTimestamp("updated_at")));
                row.put("completedAt", local(rs.getTimestamp("completed_at")));
            }
        }
        return row;
    }

    private Map<String, Long> counts(String sql, MapSqlParameterSource params) {
        Map<String, Long> result = new LinkedHashMap<>();
        jdbc.query(sql, params, rs -> {
            result.put(rs.getString("k"), rs.getLong("n"));
        });
        return result;
    }

    private static LocalDateTime local(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime().withNano(0);
    }

    private Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime().atZone(clock.getZone()).toInstant();
    }

    private static long number(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
