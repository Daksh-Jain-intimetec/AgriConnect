-- Phases 6-8: procurement and payment, notifications, the readiness advisor and the AI gate.
-- The procurement, payment and advisor tables were created empty in V1; columns added here are filled by the
-- application from the first row on.

-- Payment permission for a centre manager is granted per centre by an admin (requirements section 3).
ALTER TABLE staff_centre_assignments
    ADD COLUMN can_manage_payments BOOLEAN NOT NULL DEFAULT FALSE AFTER can_manage_rates;

-- Centre, crop, farmer and date are copied from the booking so lists and reports need no joins.
ALTER TABLE procurements
    ADD COLUMN centre_id         BIGINT        NOT NULL AFTER inspection_id,
    ADD COLUMN crop_id           BIGINT        NOT NULL AFTER centre_id,
    ADD COLUMN farmer_id         BIGINT        NOT NULL AFTER crop_id,
    ADD COLUMN procurement_date  DATE          NOT NULL AFTER farmer_id,
    ADD COLUMN accepted_qty      DECIMAL(12,2) NOT NULL AFTER procurement_date,
    ADD COLUMN adjustment_reason VARCHAR(300)  NULL AFTER net_amount,
    ADD COLUMN decision_reason   VARCHAR(300)  NULL AFTER approved_at,
    ADD COLUMN updated_at        DATETIME(6)   NOT NULL AFTER created_at,
    ADD COLUMN version           BIGINT        NOT NULL DEFAULT 0 AFTER updated_at,
    ADD CONSTRAINT fk_proc_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    ADD CONSTRAINT fk_proc_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    ADD CONSTRAINT fk_proc_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id),
    ADD CONSTRAINT uk_proc_inspection UNIQUE (inspection_id),
    ADD CONSTRAINT ck_proc_adjusted CHECK (approved_qty <= accepted_qty),
    ADD INDEX ix_proc_centre (centre_id, status, created_at),
    ADD INDEX ix_proc_farmer (farmer_id, created_at),
    ADD INDEX ix_proc_date (procurement_date, centre_id);

ALTER TABLE payments
    ADD COLUMN centre_id    BIGINT      NOT NULL AFTER procurement_id,
    ADD COLUMN farmer_id    BIGINT      NOT NULL AFTER centre_id,
    ADD COLUMN completed_at DATETIME(6) NULL AFTER updated_at,
    ADD CONSTRAINT fk_payment_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    ADD CONSTRAINT fk_payment_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id),
    ADD CONSTRAINT ck_payment_attempts CHECK (attempt_count >= 0),
    ADD INDEX ix_payment_centre (centre_id, status, created_at),
    ADD INDEX ix_payment_farmer (farmer_id, created_at);

ALTER TABLE payment_status_history ADD INDEX ix_psh_payment (payment_id, changed_at);

ALTER TABLE notifications ADD INDEX ix_notif_user_created (user_id, created_at);

-- Advisor rule sets: input limits and the congestion penalty used in slot ranking. At most one active version
-- per crop, enforced by the unique generated column.
ALTER TABLE readiness_rule_sets
    ADD COLUMN max_days_since_harvest INT          NOT NULL DEFAULT 365 AFTER stale_days,
    ADD COLUMN wait_medium_minutes    INT          NOT NULL DEFAULT 15 AFTER unlikely_threshold,
    ADD COLUMN wait_high_minutes      INT          NOT NULL DEFAULT 45 AFTER wait_medium_minutes,
    ADD COLUMN penalty_medium         DECIMAL(4,2) NOT NULL DEFAULT 0.10 AFTER wait_high_minutes,
    ADD COLUMN penalty_high           DECIMAL(4,2) NOT NULL DEFAULT 0.25 AFTER penalty_medium,
    ADD COLUMN notes                  VARCHAR(300) NULL AFTER penalty_high,
    ADD COLUMN activated_at           DATETIME(6)  NULL AFTER active,
    ADD COLUMN active_crop_id BIGINT AS (IF(active, crop_id, NULL)) STORED,
    ADD CONSTRAINT uk_rule_set_active UNIQUE (active_crop_id),
    ADD CONSTRAINT fk_rule_set_creator FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT ck_rule_max_days CHECK (max_days_since_harvest >= stale_days),
    ADD CONSTRAINT ck_rule_waits CHECK (wait_medium_minutes > 0 AND wait_high_minutes > wait_medium_minutes),
    ADD CONSTRAINT ck_rule_penalties CHECK (penalty_medium >= 0 AND penalty_high >= penalty_medium AND penalty_high <= 1);

ALTER TABLE readiness_assessments
    ADD COLUMN moisture_band VARCHAR(20) NOT NULL AFTER storage_condition,
    ADD CONSTRAINT uk_ra_booking UNIQUE (booking_id),
    ADD INDEX ix_ra_centre (centre_id, created_at);

ALTER TABLE centre_ai_enablement ADD COLUMN updated_at DATETIME(6) NULL AFTER last_counted_at;

-- Placeholder advisor rule sets, using the document's default weights (40/20/15/25). Replace the thresholds with
-- owner-supplied values on Admin -> Advisor rule sets (a new version; this one stays as history).
INSERT INTO readiness_rule_sets (crop_id, version_number, moisture_min, moisture_max, moisture_zero_limit, fresh_days,
                                 stale_days, max_days_since_harvest, weight_moisture, weight_freshness, weight_storage,
                                 weight_evidence, storage_mapping, min_evidence_samples, likely_threshold,
                                 unlikely_threshold, notes, active, activated_at, created_at)
SELECT c.id, 1, v.mmin, v.mmax, v.mzero, 30, 120, 365, 40, 20, 15, 25,
       JSON_OBJECT('Warehouse or covered godown', 1.0, 'Covered shed', 0.8, 'Tarpaulin in the open', 0.5,
                   'Open field', 0.2),
       30, 70, 45, 'Placeholder values seeded by migration V5', TRUE, NOW(6), NOW(6)
  FROM crops c
  JOIN (SELECT 'WHEAT' AS code, 10.00 AS mmin, 14.00 AS mmax, 20.00 AS mzero
        UNION ALL SELECT 'PADDY', 14.00, 17.00, 22.00
        UNION ALL SELECT 'MAIZE', 12.00, 15.00, 20.00) v ON v.code = c.code
 WHERE NOT EXISTS (SELECT 1 FROM readiness_rule_sets r WHERE r.crop_id = c.id);

INSERT INTO system_settings (setting_key, setting_value, description, updated_at)
SELECT * FROM (SELECT 'advisor.enabled' AS k, 'true' AS v,
                      'Whether the readiness advisor runs at all (centres must also pass the AI gate)' AS d, NOW(6) AS t
               UNION ALL SELECT 'payment.max-attempts', '3', 'Payment attempts allowed before a payment must go on hold', NOW(6)
               UNION ALL SELECT 'forecast.window-weeks', '4', 'Weeks of history the demand forecast averages', NOW(6)) s
 WHERE NOT EXISTS (SELECT 1 FROM system_settings x WHERE x.setting_key = s.k);
