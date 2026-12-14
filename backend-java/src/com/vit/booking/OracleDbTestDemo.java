package com.vit.booking;

import com.vit.booking.exception.BookingValidationException;
import com.vit.booking.model.Booking;
import com.vit.booking.repository.OracleBookingRepository;
import com.vit.booking.repository.OracleConnectionConfig;

import java.sql.Connection;
import java.time.LocalDateTime;

public class OracleDbTestDemo {
    public static void main(String[] args) {
        // 1. Verify JDBC connection first
        try (Connection conn = OracleConnectionConfig.getConnection()) {
            System.out.println("Connected to Oracle successfully! AutoCommit=" + conn.getAutoCommit());
        } catch (Exception ex) {
            System.err.println("Connection failed: " + ex.getMessage());
            return;
        }

        // 2. Test saving a booking and catching an overlap in Oracle
        OracleBookingRepository repo = new OracleBookingRepository();
        LocalDateTime start = LocalDateTime.of(2026, 12, 15, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 15, 12, 0);

        try {
            Booking saved = repo.saveBookingWithOverlapCheck(
                    1L, "ramya.cse@vit.ac.in", "JDBC Persistence Test", start, end
            );
            System.out.println("Saved in Oracle: " + saved);

            // Try an overlapping slot on the same resource
            repo.saveBookingWithOverlapCheck(
                    1L, "team.alpha@vit.ac.in", "JDBC Overlap Test",
                    LocalDateTime.of(2026, 12, 15, 11, 0),
                    LocalDateTime.of(2026, 12, 15, 13, 0)
            );
        } catch (BookingValidationException ex) {
            System.out.println("Safeguard triggered: " + ex.getMessage());
        }
    }
}