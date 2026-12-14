package com.vit.booking;

import com.vit.booking.exception.BookingValidationException;
import com.vit.booking.model.Booking;
import com.vit.booking.model.Resource;
import com.vit.booking.service.BookingService;

import java.time.LocalDateTime;

public class BookingAppDemo {
    public static void main(String[] args) {
        BookingService service = new BookingService();
        service.registerResource(
                new Resource(1L, "LAB-301", "CSE Systems Lab 301", "LAB", 60, true)
        );

        LocalDateTime t10 = LocalDateTime.of(2026, 12, 12, 10, 0);
        LocalDateTime t12 = LocalDateTime.of(2026, 12, 12, 12, 0);
        LocalDateTime t11 = LocalDateTime.of(2026, 12, 12, 11, 0);
        LocalDateTime t13 = LocalDateTime.of(2026, 12, 12, 13, 0);

        // 1. Valid booking
        Booking b1 = service.createBooking(1L, "ramya.cse@vit.ac.in", "DSA Prep", t10, t12);
        System.out.println("Created: " + b1);

        // 2. Overlapping booking should be rejected cleanly
        try {
            service.createBooking(1L, "team.alpha@vit.ac.in", "Overlap Test", t11, t13);
        } catch (BookingValidationException ex) {
            System.out.println("Blocked overlap safely: " + ex.getMessage());
        }

        // 3. Cancel first booking, then book adjacent/overlapping slot again
        service.cancelBooking(b1.getBookingId());
        Booking b2 = service.createBooking(1L, "team.alpha@vit.ac.in", "After Cancel", t11, t13);
        System.out.println("Created after cancellation: " + b2);
    }
}