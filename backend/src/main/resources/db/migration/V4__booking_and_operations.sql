-- Phase 4 (slots and booking) and Phase 5 (centre operations).

-- Who planned a slot and when it last changed. Reserved quantity is only changed by atomic UPDATE statements.
ALTER TABLE procurement_slots
    ADD COLUMN created_by BIGINT      NULL AFTER status,
    ADD COLUMN updated_at DATETIME(6) NULL AFTER created_at,
    ADD CONSTRAINT fk_slot_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    ADD INDEX ix_slot_crop_date (crop_id, slot_date, status);

UPDATE procurement_slots SET updated_at = created_at WHERE updated_at IS NULL;
ALTER TABLE procurement_slots MODIFY updated_at DATETIME(6) NOT NULL;

-- The slot date is copied onto the booking (slots are never moved) so arrivals and daily counts need no join.
ALTER TABLE bookings ADD COLUMN slot_date DATE NULL AFTER crop_id;
UPDATE bookings b JOIN procurement_slots s ON s.id = b.slot_id SET b.slot_date = s.slot_date WHERE b.slot_date IS NULL;
ALTER TABLE bookings
    MODIFY slot_date DATE NOT NULL,
    ADD INDEX ix_booking_centre_day (centre_id, slot_date, status),
    ADD INDEX ix_booking_slot (slot_id, status),
    ADD INDEX ix_booking_farmer_slot (farmer_id, slot_id, status);

-- Who called a queue entry forward, for the "record the action" part of FR-6.6.
ALTER TABLE queue_entries
    ADD COLUMN called_by BIGINT NULL AFTER called_at,
    ADD CONSTRAINT fk_queue_called_by FOREIGN KEY (called_by) REFERENCES users (id);
