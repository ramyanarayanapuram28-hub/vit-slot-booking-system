package com.vit.booking.service;

import com.vit.booking.exception.BookingValidationException;
import com.vit.booking.model.Booking;
import com.vit.booking.model.BookingStatus;
import com.vit.booking.model.Resource;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public class BookingService {
    private static final long MIN_MINUTES = 15;
    private static final long MAX_MINUTES = 480; // 8 hours max per booking

    private final Map<Long, Resource> resources = new HashMap<>();
    private final List<Booking> bookings = new ArrayList<>();
    private final AtomicLong bookingIdSequence = new AtomicLong(100);

    public void registerResource(Resource resource) {
        if (resource == null) {
            throw new BookingValidationException("Resource cannot be null");
        }
        resources.put(resource.getResourceId(), resource);
    }

    public synchronized Booking createBooking(long resourceId, String bookedBy, String purpose,
                                                LocalDateTime startTime, LocalDateTime endTime) {
        Resource resource = resources.get(resourceId);
        if (resource == null) {
            throw new BookingValidationException("Resource not found: id=" + resourceId);
        }
        if (!resource.isActive()) {
            throw new BookingValidationException("Resource is currently inactive: " + resource.getResourceCode());
        }
        if (bookedBy == null || bookedBy.isBlank()) {
            throw new BookingValidationException("Requester identifier (bookedBy) is required");
        }
        if (startTime == null || endTime == null) {
            throw new BookingValidationException("Both startTime and endTime are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BookingValidationException("endTime must be strictly after startTime");
        }

        long durationMinutes = Duration.between(startTime, endTime).toMinutes();
        if (durationMinutes < MIN_MINUTES || durationMinutes > MAX_MINUTES) {
            throw new BookingValidationException(
                    "Booking duration must be between " + MIN_MINUTES + " and " + MAX_MINUTES + " minutes"
            );
        }

        for (Booking existing : bookings) {
            if (existing.getResourceId() == resourceId && existing.overlapsWith(startTime, endTime)) {
                throw new BookingValidationException(
                        "Time slot conflict with existing booking id=" + existing.getBookingId()
                                + " (" + existing.getStartTime() + " to " + existing.getEndTime() + ")"
                );
            }
        }

        long newId = bookingIdSequence.incrementAndGet();
        Booking created = new Booking(
                newId, resourceId, bookedBy, purpose, startTime, endTime, BookingStatus.CONFIRMED
        );
        bookings.add(created);
        return created;
    }

    public synchronized Booking cancelBooking(long bookingId) {
        for (Booking booking : bookings) {
            if (booking.getBookingId() == bookingId) {
                try {
                    booking.cancel();
                    return booking;
                } catch (IllegalStateException ex) {
                    throw new BookingValidationException(ex.getMessage());
                }
            }
        }
        throw new BookingValidationException("Booking not found: id=" + bookingId);
    }

    public List<Booking> getBookingsForResource(long resourceId) {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookings) {
            if (b.getResourceId() == resourceId) {
                result.add(b);
            }
        }
        return result;
    }
}