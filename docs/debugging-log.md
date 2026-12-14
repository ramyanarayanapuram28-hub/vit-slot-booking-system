# Debugging Log — VIT Slot & Resource Booking System

## 1. Oracle Authentication & Pluggable Database (`ORA-01017`)
- **Symptom:** Logon denied when connecting as `ramya` or hitting `/api/resources` before environment variables were set in the server shell.
- **Root Cause:** Connecting to the root container instead of `FREEPDB1`, missing user/privileges initially, or launching `BookingApiServer` without `ORACLE_JDBC_URL`, `ORACLE_DB_USER`, and `ORACLE_DB_PASSWORD` exported in that same terminal session.
- **Fix:** Switched to `FREEPDB1`, created the `ramya` schema user with session/object privileges, and set `ORACLE_JDBC_URL`, `ORACLE_DB_USER`, and `ORACLE_DB_PASSWORD` in the terminal running `BookingApiServer` before starting Java.

## 2. SQL*Plus `&` Substitution Prompt
- **Symptom:** SQL*Plus prompted for substitution variables when running scripts or inserting strings containing `&` (such as `"Java Concurrency & DSA Study Session"`).
- **Root Cause:** SQL*Plus treats `&` as a define prefix by default.
- **Fix:** Ran `SET DEFINE OFF;` before executing scripts/inserts in SQL*Plus.

## 3. Foreign Key Violation on Unseeded Resource (`ORA-02291`)
- **Symptom:** Inserting or testing a booking against a missing `resource_id` failed with `ORA-02291` (`FK_BOOKINGS_RESOURCE`).
- **Root Cause:** Parent `resources` rows had not yet been seeded in `ramya`'s schema.
- **Fix:** Executed `sql/01_schema_oracle.sql` followed by `sql/02_seed_data.sql` (`LAB-301`, `ROOM-204`, `HALL-02` and initial bookings).

## 4. Duplicate Seed Data Constraint (`ORA-00001`)
- **Symptom:** Re-running `sql/02_seed_data.sql` raised `ORA-00001` on `RESOURCES(RESOURCE_CODE)`.
- **Root Cause:** Unique constraint on `resource_code` blocked duplicate resource inserts on a second run.
- **Fix:** Confirmed the constraint protects data integrity and verified remaining rows/queries via `sql/03_queries_and_checks.sql`.

## 5. Slot Overlap Detection (`409 Conflict`)
- **Symptom:** Proposed time windows overlapping an existing `CONFIRMED` booking on the same resource needed to be rejected.
- **Root Cause:** Overlapping intervals share time when `existing.start_time < new_end_time` and `existing.end_time > new_start_time` for `CONFIRMED` bookings on the same `resource_id`.
- **Fix:** Enforced overlap validation in the Java service/repository layer and surfaced `409` responses cleanly in `BookingApiServer` and `frontend-web/index.html`.