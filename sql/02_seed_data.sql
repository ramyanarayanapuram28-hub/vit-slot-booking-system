INSERT INTO resources (resource_code, resource_name, resource_type, capacity, is_active)
VALUES ('LAB-301', 'CSE Systems Lab 301', 'LAB', 60, 1);

INSERT INTO resources (resource_code, resource_name, resource_type, capacity, is_active)
VALUES ('ROOM-204', 'Project Discussion Room 204', 'ROOM', 8, 1);

INSERT INTO resources (resource_code, resource_name, resource_type, capacity, is_active)
VALUES ('HALL-02', 'Seminar Hall 02', 'HALL', 120, 1);

INSERT INTO bookings (resource_id, booked_by, purpose, start_time, end_time, status)
VALUES (
    1,
    'ramya.cse@vit.ac.in',
    'Java Concurrency & DSA Study Session',
    TIMESTAMP '2026-12-12 10:00:00',
    TIMESTAMP '2026-12-12 12:00:00',
    'CONFIRMED'
);

INSERT INTO bookings (resource_id, booked_by, purpose, start_time, end_time, status)
VALUES (
    1,
    'team.alpha@vit.ac.in',
    'DBMS Lab Practice',
    TIMESTAMP '2026-12-12 14:00:00',
    TIMESTAMP '2026-12-12 16:00:00',
    'CONFIRMED'
);

INSERT INTO bookings (resource_id, booked_by, purpose, start_time, end_time, status)
VALUES (
    2,
    'ramya.cse@vit.ac.in',
    'Mock Interview Prep',
    TIMESTAMP '2026-12-12 11:00:00',
    TIMESTAMP '2026-12-12 12:30:00',
    'CANCELLED'
);

COMMIT;