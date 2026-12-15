-- AgriConnect core schema (MySQL 8.0.16+; CHECK constraints are enforced).
-- Transactional records are never hard-deleted: they carry an active flag or a terminal status.

-- ---------------------------------------------------------------- identity
CREATE TABLE roles (
    id          SMALLINT     NOT NULL PRIMARY KEY,
    code        VARCHAR(40)  NOT NULL,
    description VARCHAR(200) NOT NULL,
    CONSTRAINT uk_roles_code UNIQUE (code)
) ENGINE = InnoDB;

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(120) NOT NULL,
    email         VARCHAR(160) NOT NULL,
    mobile        VARCHAR(15)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_mobile UNIQUE (mobile),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE = InnoDB;

CREATE TABLE user_roles (
    user_id BIGINT   NOT NULL,
    role_id SMALLINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- master data
CREATE TABLE crops (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code               VARCHAR(30)  NOT NULL,
    name               VARCHAR(80)  NOT NULL,
    unit               VARCHAR(10)  NOT NULL,
    quality_parameters JSON         NULL COMMENT 'Configured inspection fields: name, label, unit, min, max',
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    CONSTRAINT uk_crops_code UNIQUE (code),
    CONSTRAINT ck_crops_unit CHECK (unit IN ('KG', 'QUINTAL', 'TONNE'))
) ENGINE = InnoDB;

CREATE TABLE procurement_centres (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code       VARCHAR(20)  NOT NULL,
    name       VARCHAR(120) NOT NULL,
    district   VARCHAR(80)  NOT NULL,
    location   VARCHAR(200) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    CONSTRAINT uk_centres_code UNIQUE (code),
    INDEX ix_centres_district (district)
) ENGINE = InnoDB;

-- Officers and managers see only the centres they are assigned to.
CREATE TABLE staff_centre_assignments (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    centre_id   BIGINT      NOT NULL,
    active      BOOLEAN     NOT NULL DEFAULT TRUE,
    assigned_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_staff_centre UNIQUE (user_id, centre_id),
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_staff_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id)
) ENGINE = InnoDB;

-- Date-effective crop acceptance and rate per centre. Overlap prevention is enforced in the service layer.
CREATE TABLE centre_crop_configs (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    centre_id        BIGINT        NOT NULL,
    crop_id          BIGINT        NOT NULL,
    rate_per_unit    DECIMAL(12,2) NOT NULL,
    deductions       JSON          NULL COMMENT 'Configured deductions: code, label, type (PERCENT|FIXED_PER_UNIT), value',
    effective_from   DATE          NOT NULL,
    effective_to     DATE          NULL,
    priority         INT           NOT NULL DEFAULT 0,
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       DATETIME(6)   NOT NULL,
    CONSTRAINT fk_ccc_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_ccc_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT ck_ccc_rate CHECK (rate_per_unit > 0),
    CONSTRAINT ck_ccc_dates CHECK (effective_to IS NULL OR effective_to >= effective_from),
    INDEX ix_ccc_lookup (centre_id, crop_id, effective_from)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- farmer
CREATE TABLE farmer_profiles (
    id                  BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NOT NULL,
    village             VARCHAR(120) NULL,
    district            VARCHAR(80)  NOT NULL,
    state               VARCHAR(80)  NULL,
    verification_status VARCHAR(20)  NOT NULL,
    created_at          DATETIME(6)  NOT NULL,
    updated_at          DATETIME(6)  NOT NULL,
    version             BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_farmer_user UNIQUE (user_id),
    CONSTRAINT fk_farmer_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_farmer_verification CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'))
) ENGINE = InnoDB;

CREATE TABLE land_records (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    farmer_id           BIGINT        NOT NULL,
    survey_number       VARCHAR(50)   NOT NULL,
    village             VARCHAR(120)  NOT NULL,
    area_acres          DECIMAL(10,2) NOT NULL,
    verification_status VARCHAR(20)   NOT NULL,
    active              BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at          DATETIME(6)   NOT NULL,
    CONSTRAINT fk_land_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id),
    CONSTRAINT uk_land_survey UNIQUE (farmer_id, survey_number, village),
    CONSTRAINT ck_land_area CHECK (area_acres > 0),
    CONSTRAINT ck_land_verification CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'))
) ENGINE = InnoDB;

CREATE TABLE farmer_crops (
    id         BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    farmer_id  BIGINT        NOT NULL,
    crop_id    BIGINT        NOT NULL,
    season     VARCHAR(20)   NOT NULL,
    area_acres DECIMAL(10,2) NOT NULL,
    active     BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at DATETIME(6)   NOT NULL,
    CONSTRAINT fk_fcrop_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id),
    CONSTRAINT fk_fcrop_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT ck_fcrop_area CHECK (area_acres > 0),
    CONSTRAINT ck_fcrop_season CHECK (season IN ('KHARIF', 'RABI', 'ZAID'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- slots and booking
CREATE TABLE procurement_slots (
    id                BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    centre_id         BIGINT        NOT NULL,
    crop_id           BIGINT        NOT NULL,
    slot_date         DATE          NOT NULL,
    start_time        TIME          NOT NULL,
    end_time          TIME          NOT NULL,
    capacity_qty      DECIMAL(12,2) NOT NULL,
    reserved_qty      DECIMAL(12,2) NOT NULL DEFAULT 0,
    status            VARCHAR(20)   NOT NULL,
    created_at        DATETIME(6)   NOT NULL,
    version           BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_slot_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_slot_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT uk_slot_window UNIQUE (centre_id, crop_id, slot_date, start_time),
    CONSTRAINT ck_slot_times CHECK (end_time > start_time),
    CONSTRAINT ck_slot_capacity CHECK (capacity_qty > 0),
    CONSTRAINT ck_slot_reserved CHECK (reserved_qty >= 0 AND reserved_qty <= capacity_qty),
    CONSTRAINT ck_slot_status CHECK (status IN ('OPEN', 'CLOSED', 'INACTIVE')),
    INDEX ix_slot_search (centre_id, slot_date, status)
) ENGINE = InnoDB;

CREATE TABLE bookings (
    id                 BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reference          VARCHAR(20)   NOT NULL,
    farmer_id          BIGINT        NOT NULL,
    slot_id            BIGINT        NOT NULL,
    centre_id          BIGINT        NOT NULL,
    crop_id            BIGINT        NOT NULL,
    declared_qty       DECIMAL(12,2) NOT NULL,
    status             VARCHAR(20)   NOT NULL,
    assessment_id      BIGINT        NULL,
    created_at         DATETIME(6)   NOT NULL,
    updated_at         DATETIME(6)   NOT NULL,
    version            BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_booking_reference UNIQUE (reference),
    CONSTRAINT fk_booking_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id),
    CONSTRAINT fk_booking_slot FOREIGN KEY (slot_id) REFERENCES procurement_slots (id),
    CONSTRAINT fk_booking_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_booking_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT ck_booking_qty CHECK (declared_qty > 0),
    CONSTRAINT ck_booking_status CHECK (status IN ('CONFIRMED', 'CANCELLED', 'CHECKED_IN', 'INSPECTED', 'COMPLETED', 'NO_SHOW')),
    INDEX ix_booking_farmer (farmer_id, created_at),
    INDEX ix_booking_centre_status (centre_id, status, created_at)
) ENGINE = InnoDB;

-- Immutable: rows are only ever inserted.
CREATE TABLE booking_status_history (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id  BIGINT       NOT NULL,
    from_status VARCHAR(20)  NULL,
    to_status   VARCHAR(20)  NOT NULL,
    actor_id    BIGINT       NOT NULL,
    reason      VARCHAR(300) NULL,
    changed_at  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_bsh_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT fk_bsh_actor FOREIGN KEY (actor_id) REFERENCES users (id),
    INDEX ix_bsh_booking (booking_id, changed_at)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- centre operations
CREATE TABLE queue_entries (
    id           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id   BIGINT       NOT NULL,
    centre_id    BIGINT       NOT NULL,
    queue_date   DATE         NOT NULL,
    queue_number INT          NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    checked_in_by BIGINT      NOT NULL,
    checked_in_at DATETIME(6) NOT NULL,
    called_at    DATETIME(6)  NULL,
    service_started_at DATETIME(6) NULL,
    completed_at DATETIME(6)  NULL,
    no_show_reason VARCHAR(300) NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_queue_booking UNIQUE (booking_id),
    CONSTRAINT uk_queue_number UNIQUE (centre_id, queue_date, queue_number),
    CONSTRAINT fk_queue_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT fk_queue_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_queue_officer FOREIGN KEY (checked_in_by) REFERENCES users (id),
    CONSTRAINT ck_queue_status CHECK (status IN ('WAITING', 'CALLED', 'IN_SERVICE', 'COMPLETED', 'NO_SHOW')),
    CONSTRAINT ck_queue_number CHECK (queue_number > 0),
    INDEX ix_queue_day (centre_id, queue_date, status, queue_number)
) ENGINE = InnoDB;

CREATE TABLE inspections (
    id                 BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id         BIGINT        NOT NULL,
    attempt_number     INT           NOT NULL DEFAULT 1,
    actual_qty         DECIMAL(12,2) NOT NULL,
    accepted_qty       DECIMAL(12,2) NOT NULL,
    moisture_percent   DECIMAL(5,2)  NULL,
    quality_observations JSON        NULL,
    grade              VARCHAR(20)   NULL,
    decision           VARCHAR(25)   NOT NULL,
    remarks            VARCHAR(500)  NULL,
    officer_id         BIGINT        NOT NULL,
    inspected_at       DATETIME(6)   NOT NULL,
    CONSTRAINT fk_insp_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT fk_insp_officer FOREIGN KEY (officer_id) REFERENCES users (id),
    CONSTRAINT uk_insp_attempt UNIQUE (booking_id, attempt_number),
    CONSTRAINT ck_insp_qty CHECK (actual_qty > 0 AND accepted_qty >= 0 AND accepted_qty <= actual_qty),
    CONSTRAINT ck_insp_moisture CHECK (moisture_percent IS NULL OR (moisture_percent >= 0 AND moisture_percent <= 100)),
    CONSTRAINT ck_insp_decision CHECK (decision IN ('ACCEPTED', 'PARTIALLY_ACCEPTED', 'REJECTED'))
) ENGINE = InnoDB;

-- One procurement per booking. Rate and amounts are a snapshot and never recalculated.
CREATE TABLE procurements (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id       BIGINT        NOT NULL,
    inspection_id    BIGINT        NOT NULL,
    approved_qty     DECIMAL(12,2) NOT NULL,
    rate_per_unit    DECIMAL(12,2) NOT NULL,
    rate_config_id   BIGINT        NOT NULL,
    gross_amount     DECIMAL(14,2) NOT NULL,
    deduction_amount DECIMAL(14,2) NOT NULL,
    deduction_detail JSON          NULL,
    net_amount       DECIMAL(14,2) NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    created_by       BIGINT        NOT NULL,
    approved_by      BIGINT        NULL,
    approved_at      DATETIME(6)   NULL,
    created_at       DATETIME(6)   NOT NULL,
    CONSTRAINT uk_proc_booking UNIQUE (booking_id),
    CONSTRAINT fk_proc_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT fk_proc_inspection FOREIGN KEY (inspection_id) REFERENCES inspections (id),
    CONSTRAINT fk_proc_rate FOREIGN KEY (rate_config_id) REFERENCES centre_crop_configs (id),
    CONSTRAINT fk_proc_creator FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_proc_approver FOREIGN KEY (approved_by) REFERENCES users (id),
    CONSTRAINT ck_proc_amounts CHECK (approved_qty > 0 AND rate_per_unit > 0 AND gross_amount >= 0
        AND deduction_amount >= 0 AND net_amount = gross_amount - deduction_amount AND net_amount >= 0),
    CONSTRAINT ck_proc_status CHECK (status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED'))
) ENGINE = InnoDB;

CREATE TABLE payments (
    id               BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    procurement_id   BIGINT        NOT NULL,
    reference        VARCHAR(30)   NOT NULL,
    amount           DECIMAL(14,2) NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    attempt_count    INT           NOT NULL DEFAULT 0,
    transaction_ref  VARCHAR(40)   NULL COMMENT 'Simulated transaction reference',
    created_at       DATETIME(6)   NOT NULL,
    updated_at       DATETIME(6)   NOT NULL,
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uk_payment_reference UNIQUE (reference),
    CONSTRAINT uk_payment_procurement UNIQUE (procurement_id),
    CONSTRAINT fk_payment_proc FOREIGN KEY (procurement_id) REFERENCES procurements (id),
    CONSTRAINT ck_payment_amount CHECK (amount >= 0),
    CONSTRAINT ck_payment_status CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'ON_HOLD'))
) ENGINE = InnoDB;

CREATE TABLE payment_status_history (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    payment_id      BIGINT       NOT NULL,
    from_status     VARCHAR(20)  NULL,
    to_status       VARCHAR(20)  NOT NULL,
    idempotency_key VARCHAR(64)  NOT NULL,
    actor_id        BIGINT       NOT NULL,
    note            VARCHAR(300) NULL,
    changed_at      DATETIME(6)  NOT NULL,
    CONSTRAINT uk_psh_idempotency UNIQUE (payment_id, idempotency_key),
    CONSTRAINT fk_psh_payment FOREIGN KEY (payment_id) REFERENCES payments (id),
    CONSTRAINT fk_psh_actor FOREIGN KEY (actor_id) REFERENCES users (id)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- notifications and audit
CREATE TABLE notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    category   VARCHAR(30)  NOT NULL,
    title      VARCHAR(150) NOT NULL,
    body       VARCHAR(500) NOT NULL,
    link       VARCHAR(200) NULL,
    read_at    DATETIME(6)  NULL,
    created_at DATETIME(6)  NOT NULL,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX ix_notif_user (user_id, read_at, created_at)
) ENGINE = InnoDB;

-- Never stores passwords, tokens or banking credentials.
CREATE TABLE audit_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_id    BIGINT       NULL COMMENT 'NULL for system jobs',
    action      VARCHAR(60)  NOT NULL,
    entity_type VARCHAR(60)  NOT NULL,
    entity_id   VARCHAR(40)  NOT NULL,
    before_value JSON        NULL,
    after_value  JSON        NULL,
    reason      VARCHAR(300) NULL,
    occurred_at DATETIME(6)  NOT NULL,
    INDEX ix_audit_entity (entity_type, entity_id),
    INDEX ix_audit_time (occurred_at),
    INDEX ix_audit_actor (actor_id, occurred_at)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------- readiness advisor
CREATE TABLE readiness_rule_sets (
    id                    BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    crop_id               BIGINT      NOT NULL,
    version_number        INT         NOT NULL,
    moisture_min          DECIMAL(5,2) NOT NULL,
    moisture_max          DECIMAL(5,2) NOT NULL,
    moisture_zero_limit   DECIMAL(5,2) NOT NULL COMMENT 'Moisture at which the moisture factor reaches zero',
    fresh_days            INT         NOT NULL,
    stale_days            INT         NOT NULL COMMENT 'Days at which the freshness factor reaches zero',
    weight_moisture       INT         NOT NULL,
    weight_freshness      INT         NOT NULL,
    weight_storage        INT         NOT NULL,
    weight_evidence       INT         NOT NULL,
    storage_mapping       JSON        NOT NULL COMMENT 'Storage category -> value between 0 and 1',
    min_evidence_samples  INT         NOT NULL,
    likely_threshold      INT         NOT NULL,
    unlikely_threshold    INT         NOT NULL,
    active                BOOLEAN     NOT NULL DEFAULT FALSE,
    created_by            BIGINT      NULL,
    created_at            DATETIME(6) NOT NULL,
    CONSTRAINT uk_rule_set_version UNIQUE (crop_id, version_number),
    CONSTRAINT fk_rule_set_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT ck_rule_weights CHECK (weight_moisture + weight_freshness + weight_storage + weight_evidence = 100),
    CONSTRAINT ck_rule_moisture CHECK (moisture_min < moisture_max AND moisture_max < moisture_zero_limit),
    CONSTRAINT ck_rule_days CHECK (fresh_days > 0 AND stale_days > fresh_days),
    CONSTRAINT ck_rule_bands CHECK (unlikely_threshold < likely_threshold)
) ENGINE = InnoDB;

CREATE TABLE readiness_assessments (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    farmer_id           BIGINT        NOT NULL,
    centre_id           BIGINT        NOT NULL,
    crop_id             BIGINT        NOT NULL,
    rule_set_id         BIGINT        NOT NULL,
    moisture_percent    DECIMAL(5,2)  NOT NULL,
    days_since_harvest  INT           NOT NULL,
    storage_condition   VARCHAR(30)   NOT NULL,
    declared_qty        DECIMAL(12,2) NOT NULL,
    score               INT           NOT NULL,
    band                VARCHAR(20)   NOT NULL,
    low_confidence      BOOLEAN       NOT NULL,
    evidence_samples    INT           NOT NULL,
    evidence_lower_bound DECIMAL(6,4) NOT NULL,
    factor_breakdown    JSON          NOT NULL,
    booking_id          BIGINT        NULL,
    created_at          DATETIME(6)   NOT NULL,
    CONSTRAINT fk_ra_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id),
    CONSTRAINT fk_ra_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_ra_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT fk_ra_rule_set FOREIGN KEY (rule_set_id) REFERENCES readiness_rule_sets (id),
    CONSTRAINT fk_ra_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
    CONSTRAINT ck_ra_score CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT ck_ra_band CHECK (band IN ('LIKELY', 'UNCERTAIN', 'UNLIKELY')),
    INDEX ix_ra_farmer (farmer_id, created_at)
) ENGINE = InnoDB;

ALTER TABLE bookings
    ADD CONSTRAINT fk_booking_assessment FOREIGN KEY (assessment_id) REFERENCES readiness_assessments (id);

CREATE TABLE readiness_slot_rankings (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    assessment_id    BIGINT       NOT NULL,
    slot_id          BIGINT       NOT NULL,
    rank_position    INT          NOT NULL,
    combined_score   DECIMAL(6,2) NOT NULL,
    factor_breakdown JSON         NOT NULL,
    CONSTRAINT uk_rsr_rank UNIQUE (assessment_id, rank_position),
    CONSTRAINT fk_rsr_assessment FOREIGN KEY (assessment_id) REFERENCES readiness_assessments (id),
    CONSTRAINT fk_rsr_slot FOREIGN KEY (slot_id) REFERENCES procurement_slots (id)
) ENGINE = InnoDB;

CREATE TABLE centre_ai_enablement (
    centre_id                 BIGINT      NOT NULL PRIMARY KEY,
    completed_booking_count   INT         NOT NULL DEFAULT 0,
    threshold                 INT         NOT NULL,
    enabled                   BOOLEAN     NOT NULL DEFAULT FALSE,
    admin_disabled            BOOLEAN     NOT NULL DEFAULT FALSE,
    enabled_at                DATETIME(6) NULL,
    last_counted_at           DATETIME(6) NULL,
    CONSTRAINT fk_cae_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT ck_cae_threshold CHECK (threshold > 0)
) ENGINE = InnoDB;

-- Shared key/value configuration (e.g. cancellation policy, default AI threshold).
CREATE TABLE system_settings (
    setting_key   VARCHAR(80)  NOT NULL PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    description   VARCHAR(300) NOT NULL,
    updated_at    DATETIME(6)  NOT NULL
) ENGINE = InnoDB;
