-- Reference data and synthetic placeholders.
-- Crop thresholds, rates and advisor weights below are PLACEHOLDERS. Replace them with values
-- supplied by the project owner through the admin screens (not by editing code).

INSERT INTO roles (id, code, description) VALUES
    (1, 'FARMER', 'Registers, books slots and tracks own produce and payments'),
    (2, 'PROCUREMENT_OFFICER', 'Checks farmers in, manages the queue and records inspections at assigned centres'),
    (3, 'CENTRE_MANAGER', 'Configures and monitors assigned centres'),
    (4, 'ADMIN', 'Maintains users, master data and system-wide configuration');

INSERT INTO system_settings (setting_key, setting_value, description, updated_at) VALUES
    ('ai.enablement.threshold', '1000', 'Completed bookings a centre needs before AI features are enabled', NOW(6)),
    ('booking.cancellation.min-hours-before-slot', '12', 'Latest a farmer may cancel, in hours before slot start', NOW(6)),
    ('farmer.verification.enabled', 'true', 'Whether farmer and land records go through verification', NOW(6));

INSERT INTO crops (code, name, unit, quality_parameters, active, created_at, updated_at) VALUES
    ('WHEAT', 'Wheat', 'QUINTAL',
     JSON_ARRAY(JSON_OBJECT('name', 'moisture', 'label', 'Moisture', 'unit', '%', 'min', 0, 'max', 30),
                JSON_OBJECT('name', 'foreignMatter', 'label', 'Foreign matter', 'unit', '%', 'min', 0, 'max', 10)),
     TRUE, NOW(6), NOW(6)),
    ('PADDY', 'Paddy', 'QUINTAL',
     JSON_ARRAY(JSON_OBJECT('name', 'moisture', 'label', 'Moisture', 'unit', '%', 'min', 0, 'max', 30),
                JSON_OBJECT('name', 'damagedGrain', 'label', 'Damaged grain', 'unit', '%', 'min', 0, 'max', 10)),
     TRUE, NOW(6), NOW(6)),
    ('MAIZE', 'Maize', 'QUINTAL',
     JSON_ARRAY(JSON_OBJECT('name', 'moisture', 'label', 'Moisture', 'unit', '%', 'min', 0, 'max', 30)),
     TRUE, NOW(6), NOW(6));
