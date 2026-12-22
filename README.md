# AgriConnect

Smart Farmer Procurement Management System: a React website, a Spring Boot REST API and a MySQL database.

| Part | Path | Stack |
|------|------|-------|
| Back end | `backend/` | Java 21, Spring Boot 3.5, Spring Data JPA, Spring Security (JWT resource server), Flyway, MySQL 8 |
| Front end | `frontend/` | React 19, React Router 7, Vite, plain CSS |
| Docs | `docs/` | ERD, API, decisions, approved libraries, manual test checklist |

## Status

| Phase | Scope | State |
|------:|-------|-------|
| 1 | Foundation: project skeleton, full schema (Flyway), shared building blocks | Done |
| 2 | Identity and web shell: registration, login, roles, route guards, farmer profile, land and crops, admin user management | Done |
| 3 | Master data: crop master with quality parameters, centre master, crop acceptance, date-effective rates, staff assignment and rate permission, shared configuration | Done |
| 4 | Slots and booking: slot planner, centre directory, booking with concurrency-safe capacity, cancellation policy, booking lists | Done |
| 5 | Centre operations: arrivals, check-in by reference, queue tokens, call next, no-show, inspection with quality observations | Done |
| 6 | Procurement and payment: prepare and approve at the day's rate, itemised deductions, simulated payments with idempotent status updates | Done |
| 7 | Dashboards, reports with CSV export, in-app notifications, Readiness Advisor (scoring, slot ranking, rule set versions, accuracy report), AI enablement gate | Done |
| 8 | Quality and AI: tests, audit log viewer, system health, security review, performance check, demand forecast | Done |

See `docs/security-review.md` and `docs/performance.md` for the Phase 8 reviews.

## Prerequisites (Windows)

* JDK 21 (for example Eclipse Temurin 21), with `JAVA_HOME` set
* Maven 3.9+
* Node.js 20+ (22 LTS recommended)
* MySQL 8.0.16 or newer (CHECK constraints must be enforced)

## 1. Create the database

In the MySQL shell, as root:

```sql
CREATE DATABASE agriconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'agriconnect'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT ALL ON agriconnect.* TO 'agriconnect'@'localhost';
```

Flyway creates every table on first start; do not create tables by hand.

## 2. Configuration

Secrets are read from environment variables only. See `.env.example` for the full list. In PowerShell:

```powershell
$env:AGRICONNECT_DB_PASSWORD = "choose-a-password"
$env:AGRICONNECT_JWT_SECRET  = [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }))
$env:AGRICONNECT_ADMIN_EMAIL = "admin@agriconnect.test"
$env:AGRICONNECT_ADMIN_MOBILE = "9000000001"
$env:AGRICONNECT_ADMIN_PASSWORD = "Admin12345"
```

The three `AGRICONNECT_ADMIN_*` values create the first administrator on the first start only.

## 3. Run the back end

```powershell
cd backend
mvn spring-boot:run
```

The API listens on http://localhost:8080. Check http://localhost:8080/api/health.

## 4. Run the website

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The dev server forwards `/api` calls to the back end.

## Tests

```powershell
cd backend;  mvn test        # domain and service tests: plain Java, hand-written fakes, no database needed
cd frontend; npm test        # Vitest + React Testing Library
```

`DomainPurityTest` fails the build if any `domain` package imports Spring, JPA or Hibernate.
Manual end-to-end scenarios are in `docs/e2e-checklist.md`.

## Code layout (back end)

Feature packages, each split the same way:

```
com.agriconnect.<feature>
  domain/        plain Java: entities' rules, value objects, repository interfaces (ports). No framework imports.
  application/   use-case services: transactions, authorisation, audit
  persistence/   JPA entities and adapters that implement the domain ports
  web/           controllers and request/response DTOs
```

Features so far: `shared`, `audit`, `identity`, `farmer`, `crop`.
