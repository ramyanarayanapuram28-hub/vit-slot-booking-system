-- 1. Check overlapping CONFIRMED bookings for a given resource and proposed window
-- Proposed window: 2026-12-12 11:00:00 to 13:00:00 on resource_id = 1
-- Expected: conflicts with the 10:00 - 12:00 booking, NOT the CANCELLED booking on resource_id = 2
SELECT
    booking_id,
    resource_id,
    booked_by,
    start_time,
    end_time,
    status
FROM bookings
WHERE resource_id = :resource_id
  AND status = 'CONFIRMED'
  AND start_time < :new_end_time
  AND end_time > :new_start_time;

-- 2. List all CONFIRMED bookings for a specific date ordered chronologically
SELECT
    b.booking_id,
    r.resource_code,
    r.resource_name,
    b.booked_by,
    b.purpose,
    b.start_time,
    b.end_time,
    b.status
FROM bookings b
JOIN resources r
  ON b.resource_id = r.resource_id
WHERE b.status = 'CONFIRMED'
  AND TRUNC(b.start_time) = DATE '2026-12-12'
ORDER BY r.resource_code, b.start_time;

-- 3. Booking count and total confirmed hours per resource (analytical/reporting query)
SELECT
    r.resource_code,
    r.resource_name,
    COUNT(CASE WHEN b.status = 'CONFIRMED' THEN 1 END) AS confirmed_count,
    COUNT(CASE WHEN b.status = 'CANCELLED' THEN 1 END) AS cancelled_count,
    NVL(
        SUM(
            CASE
                WHEN b.status = 'CONFIRMED'
                THEN EXTRACT(HOUR FROM (b.end_time - b.start_time))
                   + EXTRACT(MINUTE FROM (b.end_time - b.start_time)) / 60
                ELSE 0
            END
        ),
        0
    ) AS confirmed_hours
FROM resources r
LEFT JOIN bookings b
  ON r.resource_id = b.resource_id
GROUP BY r.resource_code, r.resource_name
ORDER BY r.resource_code;

-- 4. Inspect execution plan for the overlap query (great DBMS / Oracle SQL talking point)
EXPLAIN PLAN FOR
SELECT booking_id
FROM bookings
WHERE resource_id = 1
  AND status = 'CONFIRMED'
  AND start_time < TIMESTAMP '2026-12-12 13:00:00'
  AND end_time > TIMESTAMP '2026-12-12 11:00:00';

SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY);
```[cite: 3]

---

### Try Two Quick Safeguard Tests in Oracle
After your seed rows are inserted, test what happens when bad data hits the database directly:
1. **Invalid time range (`end_time <= start_time`):** Try inserting a booking where `end_time` is earlier than or equal to `start_time`—it should fail with a check-constraint violation (`ORA-02290`).
2. **Non-existent resource (`resource_id = 999`):** Try inserting a booking for `resource_id = 999`—it should fail with a foreign-key violation (`ORA-02291`).

Did `01_schema_oracle.sql` and `02_seed_data.sql` run cleanly in Oracle for you, and if you hit any error or want to adjust the schema first, paste it here before we write the **Java** domain and booking-validation classes?