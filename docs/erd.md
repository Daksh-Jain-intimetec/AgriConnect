# Entity relationship diagram

Source of truth: `backend/src/main/resources/db/migration/V1__core_schema.sql`. Render this file in any
Markdown viewer with Mermaid support (GitHub, VS Code with a Mermaid extension).

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : grants
    users ||--o| farmer_profiles : "is (farmer)"
    users ||--o{ staff_centre_assignments : "works at"
    procurement_centres ||--o{ staff_centre_assignments : staffs

    farmer_profiles ||--o{ land_records : owns
    farmer_profiles ||--o{ farmer_crops : declares
    crops ||--o{ farmer_crops : "declared as"

    procurement_centres ||--o{ centre_crops : accepts
    crops ||--o{ centre_crops : "accepted at"
    procurement_centres ||--o{ centre_crop_configs : "rate schedule"
    crops ||--o{ centre_crop_configs : "rated in"

    procurement_centres ||--o{ procurement_slots : offers
    crops ||--o{ procurement_slots : "for crop"

    farmer_profiles ||--o{ bookings : makes
    procurement_slots ||--o{ bookings : reserves
    bookings ||--o{ booking_status_history : "history"
    bookings ||--o| queue_entries : "checked in as"
    bookings ||--o{ inspections : "inspected in"
    bookings ||--o| procurements : "procured as"
    inspections ||--o| procurements : "basis of"
    centre_crop_configs ||--o{ procurements : "rate snapshot from"
    procurements ||--o| payments : "paid by"
    payments ||--o{ payment_status_history : "history"

    users ||--o{ notifications : receives
    users ||--o{ audit_logs : "acts in"

    crops ||--o{ readiness_rule_sets : "versioned rules"
    readiness_rule_sets ||--o{ readiness_assessments : "scored with"
    farmer_profiles ||--o{ readiness_assessments : runs
    readiness_assessments ||--o{ readiness_slot_rankings : ranks
    procurement_slots ||--o{ readiness_slot_rankings : "ranked slot"
    readiness_assessments |o--o| bookings : "linked to"
    procurement_centres ||--|| centre_ai_enablement : "AI gate"
```

## Key integrity rules enforced by the database

| Rule | Constraint |
|------|-----------|
| 0 ≤ reserved quantity ≤ capacity | `ck_slot_reserved` |
| Slot end after start, positive capacity | `ck_slot_times`, `ck_slot_capacity` |
| One queue entry per booking | `uk_queue_booking` |
| Queue number unique per centre and day | `uk_queue_number` |
| One procurement per booking | `uk_proc_booking` |
| Net = gross − deductions, never negative | `ck_proc_amounts` |
| One payment per procurement; idempotent status changes | `uk_payment_procurement`, `uk_psh_idempotency` |
| Advisor weights add up to 100 | `ck_rule_weights` |
| Unique email, mobile, centre code, crop code, booking reference | `uk_*` |
| One acceptance row per centre and crop | `uk_centre_crops` |
| Rate positive, end date not before start, priority not negative | `ck_ccc_rate`, `ck_ccc_dates`, `ck_ccc_priority` |

Rate overlap (FR-3.5) is checked in the service layer while holding a row lock on the matching `centre_crops`
row, so two people saving rates for the same centre and crop at once cannot both slip through.

V4 adds `bookings.slot_date` (copied from the slot, which never moves), `procurement_slots.created_by` and
`updated_at`, and `queue_entries.called_by`. Slot capacity is reserved and released only by conditional UPDATE
statements, so the `ck_slot_reserved` check is never the first line of defence. Queue numbers are handed out while
holding a lock on the centre row; `uk_queue_number` backs this up.

## V5 (Phases 6–8)
* `procurements` gains centre, crop, farmer, procurement date, accepted quantity, adjustment and decision reasons,
  with one procurement per inspection and approved ≤ accepted.
* `payments` gains centre, farmer and completed time; `staff_centre_assignments.can_manage_payments` added.
* `readiness_rule_sets` gains wait bands, penalties, max days since harvest, notes and activation time, with at most
  one active version per crop; `readiness_assessments` gains the moisture band and one booking per assessment.
* Seeds placeholder rule sets (v1) for wheat, paddy and maize and the settings `advisor.enabled`,
  `payment.max-attempts` and `forecast.window-weeks`.
