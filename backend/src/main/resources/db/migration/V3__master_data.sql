-- Phase 3: crop and centre master data, crop acceptance, rate schedules and staff permissions.

-- Which crops a centre currently accepts. Kept apart from rates so a manager can switch acceptance
-- on and off without rate permission. The row also serves as the lock for rate-overlap checks.
CREATE TABLE centre_crops (
    id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    centre_id   BIGINT      NOT NULL,
    crop_id     BIGINT      NOT NULL,
    accepting   BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_by  BIGINT      NULL,
    updated_at  DATETIME(6) NOT NULL,
    CONSTRAINT uk_centre_crops UNIQUE (centre_id, crop_id),
    CONSTRAINT fk_cc_centre FOREIGN KEY (centre_id) REFERENCES procurement_centres (id),
    CONSTRAINT fk_cc_crop FOREIGN KEY (crop_id) REFERENCES crops (id),
    CONSTRAINT fk_cc_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE = InnoDB;

-- centre_crop_configs holds the date-effective rate schedule for a centre and crop.
ALTER TABLE centre_crop_configs
    ADD COLUMN created_by BIGINT      NULL AFTER active,
    ADD COLUMN updated_at DATETIME(6) NULL AFTER created_at,
    ADD COLUMN version    BIGINT      NOT NULL DEFAULT 0 AFTER updated_at,
    ADD CONSTRAINT fk_ccc_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD CONSTRAINT ck_ccc_priority CHECK (priority >= 0);

UPDATE centre_crop_configs SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE centre_crop_configs MODIFY updated_at DATETIME(6) NOT NULL;

-- Rate permission for a centre manager is granted per centre by an admin (requirements section 3).
ALTER TABLE staff_centre_assignments
    ADD COLUMN can_manage_rates BOOLEAN NOT NULL DEFAULT FALSE AFTER active,
    ADD COLUMN assigned_by      BIGINT  NULL AFTER can_manage_rates,
    ADD CONSTRAINT fk_staff_assigned_by FOREIGN KEY (assigned_by) REFERENCES users (id),
    ADD INDEX ix_staff_centre (centre_id, active);

ALTER TABLE crops ADD INDEX ix_crops_name (name);
ALTER TABLE procurement_centres ADD INDEX ix_centres_name (name);

-- Setting keys such as booking.cancellation.min-hours-before-slot are used as audit entity ids.
ALTER TABLE audit_logs MODIFY entity_id VARCHAR(80) NOT NULL;
