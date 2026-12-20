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

Status codes: 400 validation, 401 not signed in / expired / inactive, 403 wrong role or not the owner,
404 not found, 409 conflict (duplicate, concurrent edit, invalid transition).
