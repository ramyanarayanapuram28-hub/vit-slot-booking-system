package com.vit.booking.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

public class Booking {
    private final long bookingId;
    private final long resourceId;
    private final String bookedBy;
    private final String purpose;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private BookingStatus status;
    private final Instant createdAt;
    private Instant updatedAt;

    public Booking(long bookingId, long resourceId, String bookedBy, String purpose,
                   LocalDateTime startTime, LocalDateTime endTime, BookingStatus status) {
        this.bookingId = bookingId;
        this.resourceId = resourceId;
        this.bookedBy = Objects.requireNonNull(bookedBy, "bookedBy must not be null").trim();
        this.purpose = purpose == null ? "" : purpose.trim();
        this.startTime = Objects.requireNonNull(startTime, "startTime must not be null");
        this.endTime = Objects.requireNonNull(endTime, "endTime must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public boolean overlapsWith(LocalDateTime candidateStart, LocalDateTime candidateEnd) {
        return this.status == BookingStatus.CONFIRMED
                && this.startTime.isBefore(candidateEnd)
                && this.endTime.isAfter(candidateStart);
    }

    public void cancel() {
        if (this.status == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking is already cancelled");
        }
        this.status = BookingStatus.CANCELLED;
        this.updatedAt = Instant.now();
    }

    public long getBookingId() { return bookingId; }
    public long getResourceId() { return resourceId; }
    public String getBookedBy() { return bookedBy; }
    public String getPurpose() { return purpose; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public BookingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public String toString() {
        return String.format(
                "Booking{id=%d, resourceId=%d, by='%s', %s -> %s, status=%s}",
                bookingId, resourceId, bookedBy, startTime, endTime, status
        );
    }
}