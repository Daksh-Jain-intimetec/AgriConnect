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

## Design choices made during Phases 6–8

### Procurement and payment (Phase 6)
* **Two steps.** Centre staff (officer or manager) *prepare* a procurement from an accepted or partly accepted
  inspection; it waits as Pending approval. The centre's manager or an admin then *approves* or *declines*.
  A manager may approve a procurement they prepared themselves; the audit log shows both steps.
* **Rate snapshot at approval** (FR-8.3). Amounts are calculated at preparation for display and recalculated at the
  rate in effect on the approval day, then stored with the rate id, every deduction line and the totals. Later rate
  changes never alter a stored procurement.
* **Quantity** defaults to the accepted quantity. It can only be lowered, never raised, and lowering needs a reason.
* **Deductions** are a percentage of the gross or a fixed amount per unit. If they exceed the gross, the procurement
  is refused (`DEDUCTIONS_EXCEED_AMOUNT`) rather than paying a negative amount.
* **Decline** needs a reason the farmer sees and completes the booking with no payment. A rejected inspection now
  completes the booking straight away.
* **Payments are simulated.** Approval opens a Pending payment. Status moves: Pending → Processing or On hold;
  Processing → Completed, Failed or On hold; Failed → Processing or On hold; On hold → Pending or Processing.
  Completed is final and gets a simulated transaction reference (`SIM-…`). Failed and On hold need a note.
* **Payment permission** is granted per centre by an admin (like rate permission). Managers without it can view
  payments only. Processing attempts are capped by `payment.max-attempts` (default 3).
* **Idempotency** (FR-9.5): every status change carries a request key. The same key and status again returns the
  payment unchanged; the same key with another status is refused (`IDEMPOTENCY_KEY_REUSED`). The payment row is
  locked during a change, so parallel updates run one after another. Tested: 4 identical parallel requests gave one
  change; Completed and Failed sent together gave one Completed and one refusal.

### Notifications, dashboards and reports (Phase 7)
* **In-app notifications only** in this release, written in the same transaction as the event, so nobody is told about
  a change that rolled back. Farmers hear about bookings, cancellations, check-in, being called, inspection,
  procurement and payment; managers hear about procurements waiting for approval and the AI gate opening. SMS and
  email can be added behind the same `Notifier` interface later.
* **Reports** cover bookings, procurements and payments with date, centre, crop and status filters. Managers report
  on centres they manage; admins on any or all. A range is at most 366 days. CSV exports are capped at 10,000 rows,
  quote fields per RFC 4180, prefix text starting with `= + - @` with an apostrophe so spreadsheets cannot run it,
  include a UTF-8 byte order mark for Excel, and are written to the audit log.

### Readiness Advisor and AI gate (Phase 7)
* **Score** = moisture (40) + freshness (20) + storage (15) + past acceptance (25) by default; all weights, ranges and
  thresholds live in a **versioned rule set per crop**. Saving creates a new version; old results keep theirs.
  Rollback is "make an older version active". The seeded values are placeholders for agronomy staff to replace.
* **Past acceptance** uses the Wilson lower bound (95%) of accepted inspections at that centre for that crop *in the
  same moisture band*, so wet produce is not judged by the record of dry produce. With fewer than the minimum samples
  (default 30) the factor is scaled down and the band can never be "Likely".
* **Bands**: Likely at 70 or more, Unlikely below 45, Uncertain between. Always labelled as an estimate.
* **Slot ranking** (up to 10 open slots in the next 14 days): readiness fit at the arrival date × how much of the
  quantity fits, minus a congestion penalty from the average wait at that weekday and time over the last 12 weeks.
  Moisture is assumed unchanged until arrival; freshness counts the extra days.
* **The advisor never books.** A farmer can book from a ranked slot; the booking links to the check, and staff see it
  as a note on the booking page. A check can be linked to one booking only.
* **AI gate** (FR-12): a centre's AI features open when its completed bookings reach `ai.enablement.threshold`
  (default 1000) and stay open even if the threshold is raised later. Counts run nightly at 00:30 and on server
  start, and an admin can recount. An admin can switch AI off (and on) per centre with a reason. Closed centres show
  "AI coming soon" with progress such as 412 / 1000.
* **Accuracy report** compares bands with inspection decisions per rule set version. Likely is right when produce was
  accepted or partly accepted; Unlikely when rejected; Uncertain is not scored.

### Quality and AI (Phase 8)
* **Demand forecast** for managers: the average booked quantity on the same weekday over the last
  `forecast.window-weeks` (default 4) weeks, with its mean absolute error over recent days. Only where AI is enabled.
  It only informs; it never changes capacity.
* **Business time zone.** The server pins its time zone to India time (`Asia/Kolkata`, overridable with
  `AGRICONNECT_TIME_ZONE`). Without this, a server running in UTC showed a 14:00 slot as 08:30. On a PC already set
  to India time nothing changes.

## Farmer onboarding, locations and the soft redesign (V6)

- **Mobile OTP.** Farmers confirm their number with a 6-digit code. Codes are stored only as an HMAC (keyed from the JWT secret), expire after 5 minutes, allow 5 tries, can be resent after 60 seconds and at most 5 times an hour. All limits are in Shared configuration. No SMS provider is connected yet: the code is written to the back-end log (mobile masked), and with `AGRICONNECT_OTP_SHOW_CODE=true` it is also shown on the page for local testing. Changing the mobile number means verifying again.
- **Booking gate.** With `farmer.verification.enabled` on, a farmer can book or run a readiness check only when the mobile number is verified, at least one land record is verified, and the account is not on hold. The dashboard shows one "next step" banner until then.
- **Land records.** Each record needs survey number, state/district/village from the picklists, a free-text address and 1–5 documents (PDF, JPG or PNG, 5 MB each, checked by file content, not by name). Admins verify or reject with a reason; a rejected record can be fixed and resubmitted. Documents are stored on disk under `AGRICONNECT_UPLOAD_DIR` and only the owner or an admin can download them.
- **Locations.** States and districts are seeded (36 states/UTs, ~725 districts). Villages are added by admins in bulk on the Locations page, and existing free-text villages were converted during the migration. Every address in the system (farmer, land, centre, filters) is picked from these lists, and the server rejects a district that does not belong to the chosen state.
- **Codes.** Farmer IDs are `KIS-00001` style and centre codes `INPC00001` style, issued from a `code_sequences` table so they never repeat. Existing centres were renumbered by id during the migration; existing farmers got codes in id order.
- **Crop requirements.** A manager (or admin) publishes what a centre wants to buy; every farmer in the centre's district who has declared that crop is notified at once, and farmers see current requirements on their dashboard.
- **Admin user editing.** Admins can change name, email and mobile for any user, and for farmers also their address and account verification status (with a reason the farmer sees).
- **Excel reports.** Reports download as `.xlsx` by default (CSV is still offered). The workbook is written with the JDK's zip support, so no spreadsheet library was added.
- **Look and navigation.** Soft white cards, pastel status pills and a white collapsible side panel with icons. The side panel is the only navigation: dashboards show information and at most one "next step" button. The panel state is remembered per browser.
