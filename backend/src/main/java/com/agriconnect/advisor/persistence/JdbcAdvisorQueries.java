package com.agriconnect.advisor.persistence;

import com.agriconnect.advisor.domain.AcceptanceBand;
import com.agriconnect.advisor.domain.AdvisorQueries;
import com.agriconnect.advisor.domain.Evidence;
import com.agriconnect.advisor.domain.MoistureBand;
import com.agriconnect.advisor.domain.RuleSet;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Read-only aggregate queries over past operations. Plain SQL, because they are reports, not entities. */
@Repository
public class JdbcAdvisorQueries implements AdvisorQueries {

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcAdvisorQueries(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Evidence evidence(long centreId, long cropId, RuleSet rules, MoistureBand band) {
        String condition = switch (band) {
            case BELOW_RANGE -> "i.moisture_percent < :min";
            case IN_RANGE -> "i.moisture_percent BETWEEN :min AND :max";
            case SLIGHTLY_ABOVE -> "i.moisture_percent > :max AND i.moisture_percent < :zero";
            case FAR_ABOVE -> "i.moisture_percent >= :zero";
        };
        var params = new MapSqlParameterSource().addValue("centreId", centreId).addValue("cropId", cropId)
                .addValue("min", rules.moistureMin()).addValue("max", rules.moistureMax())
                .addValue("zero", rules.moistureZeroLimit());
        return jdbc.queryForObject("""
                SELECT COUNT(*) AS samples,
                       COALESCE(SUM(i.decision IN ('ACCEPTED', 'PARTIALLY_ACCEPTED')), 0) AS successes
                  FROM inspections i JOIN bookings b ON b.id = i.booking_id
                 WHERE b.centre_id = :centreId AND b.crop_id = :cropId AND i.moisture_percent IS NOT NULL
                   AND """ + " " + condition, params,
                (rs, n) -> Evidence.of(rs.getInt("samples"), rs.getInt("successes")));
    }

    @Override
    public Map<WaitKey, Double> averageWaits(long centreId, LocalDate since) {
        var params = new MapSqlParameterSource().addValue("centreId", centreId).addValue("since", Date.valueOf(since));
        Map<WaitKey, Double> waits = new HashMap<>();
        jdbc.query("""
                SELECT DAYOFWEEK(q.queue_date) AS dow, s.start_time AS start_time,
                       AVG(TIMESTAMPDIFF(SECOND, q.checked_in_at, q.called_at)) / 60 AS minutes
                  FROM queue_entries q
                  JOIN bookings b ON b.id = q.booking_id
                  JOIN procurement_slots s ON s.id = b.slot_id
                 WHERE q.centre_id = :centreId AND q.queue_date >= :since AND q.called_at IS NOT NULL
                 GROUP BY DAYOFWEEK(q.queue_date), s.start_time""", params, rs -> {
            int mysqlDay = rs.getInt("dow");
            DayOfWeek day = mysqlDay == 1 ? DayOfWeek.SUNDAY : DayOfWeek.of(mysqlDay - 1);
            waits.put(new WaitKey(day, rs.getTime("start_time").toLocalTime()), rs.getDouble("minutes"));
        });
        return waits;
    }

    @Override
    public List<AccuracyRow> accuracy(Long centreId, LocalDate from, LocalDate to) {
        var params = new MapSqlParameterSource().addValue("centreId", centreId)
                .addValue("from", Date.valueOf(from)).addValue("to", Date.valueOf(to));
        return jdbc.query("""
                SELECT a.centre_id, r.version_number, a.crop_id, a.band, i.decision, COUNT(*) AS n
                  FROM readiness_assessments a
                  JOIN readiness_rule_sets r ON r.id = a.rule_set_id
                  JOIN bookings b ON b.id = a.booking_id
                  JOIN inspections i ON i.booking_id = a.booking_id
                 WHERE (:centreId IS NULL OR a.centre_id = :centreId) AND b.slot_date BETWEEN :from AND :to
                 GROUP BY a.centre_id, r.version_number, a.crop_id, a.band, i.decision
                 ORDER BY a.centre_id, r.version_number, a.crop_id""", params,
                (rs, n) -> new AccuracyRow(rs.getLong("centre_id"), rs.getInt("version_number"), rs.getLong("crop_id"),
                        AcceptanceBand.valueOf(rs.getString("band")), rs.getString("decision"), rs.getLong("n")));
    }

    @Override
    public Map<LocalDate, BigDecimal> dailyBookedQuantity(long centreId, long cropId, LocalDate from, LocalDate to) {
        var params = new MapSqlParameterSource().addValue("centreId", centreId).addValue("cropId", cropId)
                .addValue("from", Date.valueOf(from)).addValue("to", Date.valueOf(to));
        Map<LocalDate, BigDecimal> totals = new TreeMap<>();
        jdbc.query("""
                SELECT slot_date, SUM(declared_qty) AS qty FROM bookings
                 WHERE centre_id = :centreId AND crop_id = :cropId AND slot_date BETWEEN :from AND :to
                   AND status <> 'CANCELLED'
                 GROUP BY slot_date""", params,
                rs -> {
                    totals.put(rs.getDate("slot_date").toLocalDate(), rs.getBigDecimal("qty"));
                });
        return totals;
    }
}
