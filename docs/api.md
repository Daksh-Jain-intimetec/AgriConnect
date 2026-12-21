# API (Phases 1–3)

All responses are JSON. Errors always use this shape:

```json
{ "status": 400, "code": "VALIDATION_FAILED", "message": "Some fields need attention.",
  "fieldErrors": [{ "field": "email", "message": "Enter a valid email address." }], "timestamp": "..." }
```

Authenticated calls send `Authorization: Bearer <token>`. The caller's identity always comes from the token;
no endpoint accepts a user or farmer id for "who am I".

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET | `/api/health` | anyone | Liveness |
| POST | `/api/auth/register` | anyone | Farmer self-registration → 201 |
| POST | `/api/auth/login` | anyone | `{login, password}` → `{token, expiresAt, user}`. `login` is email or mobile |
| POST | `/api/auth/logout` | signed in | Records the logout → 204 |
| GET | `/api/auth/me` | signed in | Current user |
| GET | `/api/crops` | anyone | Active crop catalogue |
| GET / PUT | `/api/farmer/profile` | FARMER | View / update own profile |
| GET / POST | `/api/farmer/land-records` | FARMER | List / add own land records |
| POST | `/api/farmer/land-records/{id}/remove` | FARMER (owner) | Deactivate a land record |
| GET / POST | `/api/farmer/crops` | FARMER | List / declare own crops |
| POST | `/api/farmer/crops/{id}/remove` | FARMER (owner) | Deactivate a crop declaration |
| GET | `/api/admin/users?q=&role=&status=&page=&size=` | ADMIN | Paged, filtered user list (sorted by id) |
| POST | `/api/admin/users` | ADMIN | Create a staff account |
| PUT | `/api/admin/users/{id}/status` | ADMIN | `{active, reason}` |
| PUT | `/api/admin/users/{id}/roles` | ADMIN | `{roles: [...]}` |
| POST | `/api/admin/users/{id}/reset-password` | ADMIN | Returns a one-time temporary password |

### Phase 3: master data

| Method | Path | Who | Purpose |
|--------|------|-----|---------|
| GET | `/api/admin/crops?q=&status=&page=&size=` | ADMIN | Crop master list with quality parameters |
| GET / PUT | `/api/admin/crops/{id}` | ADMIN | View / edit name and quality parameters (code and unit are fixed) |
| POST | `/api/admin/crops` | ADMIN | `{code, name, unit, qualityParameters:[{name,label,unit,min,max}]}` → 201 |
| PUT | `/api/admin/crops/{id}/status` | ADMIN | `{active, reason}` |
| GET | `/api/admin/centres?q=&district=&status=&page=&size=` | ADMIN | Centre master list |
| GET / PUT | `/api/admin/centres/{id}` | ADMIN | View / edit name, district, location (code is fixed) |
| POST | `/api/admin/centres` | ADMIN | `{code, name, district, location}` → 201; code must be unique |
| PUT | `/api/admin/centres/{id}/status` | ADMIN | `{active, reason}` |
| GET | `/api/centres/mine` | staff | Centres the caller works at, with `canManage`, `canManageRates`, `canManageStaff` |
| GET | `/api/centres/{id}` | assigned staff, ADMIN | One centre with the caller's permissions |
| GET | `/api/centres/{id}/crops` | assigned staff, ADMIN | Every crop with acceptance, today's rate and the next scheduled rate |
| PUT | `/api/centres/{id}/crops/{cropId}/acceptance` | centre's manager, ADMIN | `{accepting}` |
| GET | `/api/centres/{id}/crops/{cropId}/rates` | assigned staff, ADMIN | Rate history, newest first, each with `status` SCHEDULED / CURRENT / ENDED / CANCELLED |
| POST | `/api/centres/{id}/crops/{cropId}/rates` | manager with rate permission, ADMIN | `{ratePerUnit, effectiveFrom, effectiveTo?, priority?, deductions:[{code,label,type,value}]}` → 201 |
| PUT | `/api/centres/{id}/rates/{rateId}` | manager with rate permission, ADMIN | Edit a scheduled rate; for a rate in effect only `effectiveTo` may change |
| POST | `/api/centres/{id}/rates/{rateId}/cancel` | manager with rate permission, ADMIN | Withdraw a rate that has not started |
| GET | `/api/centres/{id}/staff` | assigned staff, ADMIN | Active staff at the centre |
| GET | `/api/centres/{id}/staff/candidates?role=&q=` | centre's manager, ADMIN | Active, unassigned officers (managers: officers only) |
| POST | `/api/centres/{id}/staff` | centre's manager, ADMIN | `{userId, canManageRates}`; only admins assign managers or grant rate permission |
| POST | `/api/centres/{id}/staff/{userId}/remove` | centre's manager (officers only), ADMIN | End an assignment |
| PUT | `/api/centres/{id}/staff/{userId}/rate-permission` | ADMIN | `{canManageRates}` for a manager |
| GET | `/api/admin/settings` | ADMIN | Shared settings with type and allowed range |
| PUT | `/api/admin/settings/{key}` | ADMIN | `{value}`; checked against the setting's type and range |

Rate error codes: `RATE_OVERLAP` (same-priority dates clash), `RATE_IN_EFFECT` (price or start date of a started
rate), `RATE_CANCELLED`. Deductions: `PERCENT` is a percentage of gross (below 100); `FIXED_PER_UNIT` is rupees per
unit (below the rate).

## Phase 4: slots and booking

| Method | Path | Who | Notes |
|---|---|---|---|
| GET | `/api/centres/{id}/slots?cropId=&from=&to=` | assigned staff, ADMIN | All slots in up to 62 days, with capacity, reserved, remaining, status |
| POST | `/api/centres/{id}/slots/plan` | centre's manager, ADMIN | `{cropId, from, to, weekdays:[MONDAY…], windows:[{start,end}], capacity}` → `{created, skipped}`; existing or started windows are skipped |
| PUT | `/api/centres/{id}/slots/{slotId}/capacity` | centre's manager, ADMIN | `{capacity}`; never below what is booked |
| POST | `/api/centres/{id}/slots/{slotId}/close` / `reopen` / `remove` | centre's manager, ADMIN | Close keeps bookings (FR-4.8); remove only when nothing is booked |
| GET | `/api/directory/centres?cropId=&district=&q=` | signed in | Active centres accepting the crop, with today's rate and open slots in the next 30 days |
| GET | `/api/directory/centres/{id}/slots?cropId=&from=&to=` | signed in | Bookable slots (open, not started, space left, rate set) with the rate for that date |
| POST | `/api/bookings` | FARMER | `{slotId, quantity}` → 201 booking details. The farmer comes from the token |
| GET | `/api/bookings/my?status=&page=&size=` | FARMER | Own bookings, newest slot first |
| GET | `/api/bookings/{id}` | owner farmer, centre staff, ADMIN | Booking, queue token, inspection, history and the actions the caller may take; 404 for anyone else |
| POST | `/api/bookings/{id}/cancel` | owner until the cut-off; centre's manager or ADMIN with `{reason}` | Releases the reserved quantity |
| GET | `/api/centres/{id}/bookings?date=&status=&q=&page=&size=` | assigned staff, ADMIN | `q` matches a reference, or part of a farmer name or mobile |

Booking error codes: `INSUFFICIENT_CAPACITY`, `ALREADY_BOOKED`, `SLOT_CLOSED`, `SLOT_STARTED`, `SLOT_FULL`,
`NO_RATE`, `NOT_ACCEPTING`, `CANCELLATION_CLOSED`, `INVALID_STATUS_TRANSITION`, `BOOKING_CHANGED`.

## Phase 5: centre operations

| Method | Path | Who | Notes |
|---|---|---|---|
| GET | `/api/bookings/by-reference/{ref}` | assigned staff, ADMIN | Case-insensitive; `AC-` prefix optional; only bookings at the caller's centres |
| POST | `/api/queue/check-in/{bookingId}` | assigned staff, ADMIN | Booking must be CONFIRMED and for today → 201 with the token number |
| GET | `/api/centres/{id}/queue?date=` | assigned staff, ADMIN | The day's tokens in order, each with its booking |
| POST | `/api/centres/{id}/queue/call-next` | assigned staff, ADMIN | Calls the lowest waiting token; `QUEUE_EMPTY` if none |
| POST | `/api/queue/{entryId}/call` / `start` | assigned staff, ADMIN | Call one specific token / mark it at the counter |
| POST | `/api/queue/{entryId}/no-show` | assigned staff, ADMIN | `{reason}` required; token and booking become NO_SHOW |
| POST | `/api/bookings/{id}/no-show` | assigned staff, ADMIN | `{reason}`; for a confirmed booking that never arrived, after its slot ends |
| POST | `/api/inspections` | assigned staff, ADMIN | `{bookingId, actualQuantity, acceptedQuantity, decision, observations:{key:value}, grade?, remarks?}`; token must be called |
| GET | `/api/bookings/{id}/inspections` | owner farmer, centre staff, ADMIN | Inspection attempts |
| GET | `/api/centres/{id}/day-summary?date=` | assigned staff, ADMIN | Booking counts by status and queue counts by status |

Status codes: 400 validation, 401 not signed in / expired / inactive, 403 wrong role or not the owner,
404 not found, 409 conflict (duplicate, concurrent edit, invalid transition).
