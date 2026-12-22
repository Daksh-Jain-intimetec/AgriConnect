# Performance check (Phase 8)

Measured on 22 December 2026 on the development container (4 cores, MySQL 8.0 on the same machine), against the
smoke-test data (2 centres, 27 bookings, 224 audit entries). Each line is 40 sequential requests (20 for the readiness
check) through the full HTTP, security and database stack.

| Request | Median | 95th percentile |
|---|---:|---:|
| Centre directory | 15 ms | 18 ms |
| Open slots for a centre | 11 ms | 16 ms |
| My bookings | 13 ms | 18 ms |
| Readiness check (score, evidence, wait history, rank 10 slots, save) | 40 ms | 49 ms |
| Centre dashboard | 14 ms | 17 ms |
| Admin dashboard | 11 ms | 14 ms |
| Bookings report page | 8 ms | 12 ms |
| Audit log page | 6 ms | 8 ms |
| Notifications | 5 ms | 7 ms |

All are far inside the requirement's target of pages responding within 2–3 seconds.

## What keeps it fast at larger volumes
* Dashboards and reports are single grouped SQL queries on indexed columns (`bookings (centre_id, slot_date)`,
  `procurements (centre_id, procurement_date)`, `payments (centre_id, status)`, `audit_logs (occurred_at)` and others
  added in V4 and V5); lists are paged (at most 100 rows a page).
* The AI gate count runs nightly and stores the result, so pages never count bookings live.
* The readiness check runs a fixed number of queries (evidence count, 12-week wait averages, open slots).

## To measure on production-sized data
Load the dataset you expect (for example 100 centres and 500,000 bookings), then repeat these requests and check
the slow query log. The report date range is capped at 366 days and exports at 10,000 rows to bound the worst case.
