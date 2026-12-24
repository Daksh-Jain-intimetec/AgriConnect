package com.agriconnect.shared.persistence;

import com.agriconnect.shared.domain.CodeSequence;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * MySQL's LAST_INSERT_ID(expr) idiom: the UPDATE takes a row lock, bumps the counter and remembers the old value
 * for this connection only. It joins the caller's transaction, so a rolled-back registration also gives its number
 * back. The row lock is held until commit, which serialises code issue per series.
 */
@Component
public class JdbcCodeSequence implements CodeSequence {

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcCodeSequence(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public long next(String series) {
        int updated = jdbc.update("""
                UPDATE code_sequences SET next_value = LAST_INSERT_ID(next_value) + 1 WHERE name = :name""",
                Map.of("name", series));
        if (updated != 1) {
            throw new IllegalStateException("Unknown code series " + series);
        }
        Long value = jdbc.getJdbcTemplate().queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        if (value == null) {
            throw new IllegalStateException("No value issued for " + series);
        }
        return value;
    }
}
