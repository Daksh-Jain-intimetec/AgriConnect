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
