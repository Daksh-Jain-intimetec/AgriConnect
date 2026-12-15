# API (Phases 1–2)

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

Status codes: 400 validation, 401 not signed in / expired / inactive, 403 wrong role or not the owner,
404 not found, 409 conflict (duplicate, concurrent edit, invalid transition).
