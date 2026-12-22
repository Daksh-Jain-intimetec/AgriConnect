# Security review (Phase 8)

Reviewed on 22 December 2026 against the requirements' security section, by reading the code and by calling every
Phase 6–8 endpoint as each role on a real MySQL 8 database.

## Access control
* Every endpoint needs a signed-in user except register, login, health and the public crop list
  (`SecurityConfig`). `/api/admin/**` needs the Admin role; `/api/farmer/**` the Farmer role.
* Centre data is checked per request by `CentreAccessPolicy`: staff only see centres they are assigned to. Verified:
  a manager asking for another centre's payments or dashboard gets 403; an officer of another centre gets 404 on a
  procurement, so its existence is not revealed.
* Farmers only see their own bookings, procurements, payments, readiness checks and notifications. Verified: another
  farmer's readiness check returns 404 and cannot be used to book.
* Approve and decline need manager or admin; payment updates need admin or a per-centre payment permission that only
  an admin can grant. Verified: officer approval 403, manager without permission 403, manager granting itself 403.
* Reports, the accuracy report and forecasts are for managers (own centres) and admins; officers get 403.

## Integrity
* Procurement decisions and payment changes use conditional updates (`WHERE status = :expected`) and a row lock, so
  parallel requests cannot double-approve or double-complete. Verified with 3 parallel approvals (one succeeded) and
  parallel Completed/Failed (one succeeded).
* Payment status changes are idempotent with a request key (8–64 characters).
* Stored procurements keep their rate snapshot; past readiness results keep their rule set version.
* Audit entries are insert-only, and there is no endpoint to edit or delete them. Exports, rule set changes, AI gate
  changes, permission grants, procurement and payment changes are all audited.

## Input and output
* All SQL uses bound parameters. The report and audit queries only concatenate fixed SQL fragments from code.
* Request bodies are validated with field messages; lengths match the database columns.
* CSV exports neutralise spreadsheet formulas and quote fields; they are capped at 10,000 rows.
* Error responses never include stack traces or SQL (`server.error.include-*: never`); 500s show a generic message.

## Secrets and data
* Database password, JWT secret and the first admin's password come from environment variables only.
* Payments are simulated: no bank or card details are collected or stored. Audit values never include passwords or tokens.

## Found and fixed during this phase
* A readiness check query built SQL with a missing space (a 500 error), found on MySQL and fixed.
* Slot times were shifted by 5½ hours on a server running in UTC; the server now pins India time (see decisions).

## Not covered (recommended before production)
* Rate limiting on login and registration, HTTPS termination and security headers at the web server, a dependency
  vulnerability scan in CI, and a penetration test.
