package com.vit.booking.repository;

import com.vit.booking.exception.BookingValidationException;
import com.vit.booking.model.Booking;
import com.vit.booking.model.BookingStatus;

import java.sql.*;
import java.time.LocalDateTime;

public class OracleBookingRepository {

    private static final String OVERLAP_CHECK_SQL = """
            SELECT booking_id, start_time, end_time
            FROM bookings
            WHERE resource_id = ?
              AND status = 'CONFIRMED'
              AND start_time < ?
              AND end_time > ?
            """;

    private static final String INSERT_BOOKING_SQL = """
            INSERT INTO bookings (resource_id, booked_by, purpose, start_time, end_time, status)
            VALUES (?, ?, ?, ?, ?, 'CONFIRMED')
            """;

    private static final String CANCEL_BOOKING_SQL = """
            UPDATE bookings
            SET status = 'CANCELLED', updated_at = SYSTIMESTAMP
            WHERE booking_id = ? AND status = 'CONFIRMED'
            """;

    public Booking saveBookingWithOverlapCheck(long resourceId, String bookedBy, String purpose,
                                                LocalDateTime startTime, LocalDateTime endTime) {
        try (Connection conn = OracleConnectionConfig.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // 1. Check overlapping CONFIRMED bookings in Oracle using parameterized bind variables
                try (PreparedStatement checkStmt = conn.prepareStatement(OVERLAP_CHECK_SQL)) {
                    checkStmt.setLong(1, resourceId);
                    checkStmt.setTimestamp(2, Timestamp.valueOf(endTime));
                    checkStmt.setTimestamp(3, Timestamp.valueOf(startTime));

                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            long conflictId = rs.getLong("booking_id");
                            throw new BookingValidationException(
                                    "DB overlap conflict with booking_id=" + conflictId
                            );
                        }
                    }
                }

                // 2. Insert booking and retrieve generated BOOKING_ID
                long generatedId;
                try (PreparedStatement insertStmt =
                             conn.prepareStatement(INSERT_BOOKING_SQL, new String[]{"booking_id"})) {
                    insertStmt.setLong(1, resourceId);
                    insertStmt.setString(2, bookedBy);
                    insertStmt.setString(3, purpose);
                    insertStmt.setTimestamp(4, Timestamp.valueOf(startTime));
                    insertStmt.setTimestamp(5, Timestamp.valueOf(endTime));

                    int rows = insertStmt.executeUpdate();
                    if (rows == 0) {
                        throw new BookingValidationException("Failed to insert booking into Oracle");
                    }

                    try (ResultSet keys = insertStmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            generatedId = keys.getLong(1);
                        } else {
                            throw new BookingValidationException("Could not retrieve generated booking_id");
                        }
                    }
                }

                conn.commit();
                return new Booking(
                        generatedId, resourceId, bookedBy, purpose,
                        startTime, endTime, BookingStatus.CONFIRMED
                );
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof BookingValidationException bve) {
                    throw bve;
                }
                throw new BookingValidationException("Database error while creating booking: " + ex.getMessage());
            }
        } catch (SQLException sqlEx) {
            throw new BookingValidationException("Oracle connection error: " + sqlEx.getMessage());
        }
    }

    public boolean cancelBooking(long bookingId) {
        try (Connection conn = OracleConnectionConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(CANCEL_BOOKING_SQL)) {
            stmt.setLong(1, bookingId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new BookingValidationException("Database error while cancelling booking: " + ex.getMessage());
        }
    }
}