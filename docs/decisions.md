# Decisions and placeholders

## Confirmed on 9 Dec 2026 (requirements section 15)

The project owner chose to start with the document's recommended defaults:

1. Booking model: fixed time slots plus quantity-based capacity.
2. Queue tokens are created only after physical check-in.
3. Payments are simulated; an authorised manager or admin updates status by hand.
4. The AI gate counts COMPLETED bookings only (default threshold 1000, `system_settings.ai.enablement.threshold`).
   Once a centre passes it, it stays enabled unless an admin disables it (`centre_ai_enablement.admin_disabled`).

## Placeholders to replace with owner-supplied values

These are seeded as synthetic data so the system runs. They are configuration, not code.

| What | Where | Current placeholder |
|------|-------|---------------------|
| Crops and quality parameters | `crops` (V2 migration) | Wheat, Paddy, Maize with moisture and one other field |
| Cancellation cut-off | `system_settings.booking.cancellation.min-hours-before-slot` | 12 hours |
| Rates and deductions | `centre_crop_configs` | none; enter them on *Centre master → Crops and rates* |
| Moisture ranges, storage categories, advisor weights | `readiness_rule_sets` | none yet (Phase 7); defaults in the doc are 40/20/15/25 |

## Design choices made during Phases 1–2

* **JWT, stateless.** Tokens are signed with HS256 using Spring's built-in resource server (no extra JWT library).
  The token lives in `sessionStorage` and is sent only in the `Authorization` header, so CSRF protection is not
  needed. Every request re-reads the user, so deactivation takes effect immediately.
* **Logout** is recorded in the audit log and the website discards the token. Tokens expire after one hour.
* **Forgot password.** There is no SMS or email delivery in this release, so an admin issues a one-time temporary
  password from *Users and roles*. Self-service reset can follow once a delivery channel exists.
* **Farmer vs staff roles.** A FARMER account cannot also hold staff roles. Staff accounts are created by admins.
* **No hard deletes.** Land records and crop declarations are deactivated, not deleted.
* **Mobile numbers** are validated as 10-digit Indian numbers starting 6–9.

## Design choices made during Phase 3

* **Acceptance and rates are separate.** `centre_crops` says whether a centre takes a crop; `centre_crop_configs`
  holds the date-effective rate schedule. A manager can switch acceptance without rate permission. Phase 4 will
  offer a slot only when the crop is accepted and a rate covers the slot date.
* **Rate permission is per centre.** Admins grant it to a manager on their assignment
  (`staff_centre_assignments.can_manage_rates`), matching "rate permissions only if separately granted".
* **Overlap rule (FR-3.5).** Two active rates for the same centre and crop may overlap only if their priorities
  differ; on any date the highest-priority covering rate applies. End dates are inclusive.
* **Rates are history.** New rates cannot start in the past. Once a rate starts, only its end date can change
  (not earlier than today); a new price is a new rate. Only rates that have not started can be cancelled.
* **Codes and units are fixed.** Crop code, crop unit and centre code cannot be edited after creation because
  other records refer to them. Crops and centres are deactivated, never deleted (FR-3.6).
* **Staff assignment.** Admins assign officers and managers to centres. A centre's manager can assign and remove
  officers at that centre only, and cannot remove themselves or another manager.
* **Shared configuration.** Only known settings are editable, each with a type and range (for example the
  cancellation cut-off is 0–168 hours).

## Design choices made during Phases 4–5

* **Capacity is reserved with one conditional UPDATE** (`reserved_qty + q <= capacity_qty AND status = 'OPEN'`),
  so two farmers can never take the same remaining quantity (FR-4.6). Tested with 12 parallel bookings against a
  100-unit slot: exactly 10 of 10 units succeeded.
* **One active booking per farmer per slot.** The farmer's profile row is locked first in the booking transaction,
  so a farmer's own parallel requests run one after another.
* **Slots are planned in bulk** from a date range, weekdays and time windows. Existing windows are skipped, so a
  plan can be re-run. A booked slot can be closed (bookings stand) but not removed; capacity can never go below
  what is booked.
* **A slot is bookable only when a rate covers its date**, the crop is accepted and the centre and crop are active.
  The rate shown is indicative; Phase 6 takes the rate snapshot at procurement.
* **Farmer verification does not block booking** in this release, because verification is optional
  (`farmer.verification.enabled`). It can be made a booking condition later.
* **Cancellation.** A farmer may cancel a confirmed booking until the cut-off (`booking.cancellation.min-hours-before-slot`,
  default 12 hours) before the slot starts. After that, or for any reason, the centre's manager or an admin can
  cancel with a reason the farmer sees. Officers cannot cancel. Cancelling releases capacity.
* **Booking references** are `AC-` plus 8 random characters without 0/O/1/I, so they reveal nothing about volumes
  and can be read out over the phone. `slot_date` is copied onto the booking for daily lists.
* **Check-in only on the slot date, at an assigned centre.** Tokens are numbered per centre per day; the centre row
  is locked while numbering. Managers can run the counter too.
* **Call next uses `SKIP LOCKED`**, so officers calling at the same moment each get a different token.
* **No-show** needs a reason. A checked-in token can be marked no-show until service starts; a booking that never
  arrived can be marked no-show once its slot has ended. Capacity is not released for no-shows.
* **Inspection** needs the token to be called. Every configured quality parameter must be entered within its range;
  `moisture` is also stored in `moisture_percent`. The accepted quantity must match the decision, and remarks are
  required unless fully accepted. **Re-inspection is off** (FR-7.5): one inspection per booking, never edited.
* **Live token for farmers** (FR-6.8) is a 15-second refresh of the booking page while checked in; the queue screen
  refreshes every 15 seconds. Push notifications come with Phase 7.
