package com.metromind.service;

import java.time.LocalDateTime;

/**
 * Rules for the simulated entry and exit gates.
 * Booking does not start a journey. Expiry does not complete one.
 * A USED ticket may still exit after the 150-minute booking window,
 * because that window blocks entry, not an exit that already has a start time.
 */
public final class JourneyLifecycle {

    private JourneyLifecycle() {
    }

    public record Snapshot(
            boolean found,
            String ticketStatus,
            String journeyStatus,
            LocalDateTime bookedAt,
            LocalDateTime expiresAt,
            LocalDateTime startedAt,
            LocalDateTime completedAt) {
    }

    public record Result(boolean writeEntry, boolean writeExit, String message) {
    }

    public static Result admit(Snapshot snapshot, LocalDateTime now) {
        if (snapshot == null || !snapshot.found()) {
            return new Result(false, false, "Ticket not found.");
        }
        String ticket = TicketValidityService.displayStatus(
                snapshot.ticketStatus(), snapshot.bookedAt(), snapshot.expiresAt(), now);
        if ("CANCELLED".equals(ticket)) {
            return new Result(false, false, "Ticket cancelled.");
        }
        if ("EXPIRED".equals(ticket)) {
            return new Result(false, false, "Ticket expired.");
        }
        if ("USED".equals(ticket)) {
            if ("COMPLETED".equalsIgnoreCase(snapshot.journeyStatus())
                    || snapshot.completedAt() != null) {
                return new Result(false, false, "Journey already completed.");
            }
            if ("IN_PROGRESS".equalsIgnoreCase(snapshot.journeyStatus())
                    && snapshot.startedAt() != null) {
                return new Result(false, false, "Already admitted.");
            }
            return new Result(false, false, "Already used.");
        }
        if (!"BOOKED".equals(ticket)) {
            return new Result(false, false, "This ticket cannot be admitted.");
        }
        if (!"PLANNED".equalsIgnoreCase(snapshot.journeyStatus())
                || snapshot.startedAt() != null) {
            return new Result(false, false, "This journey cannot be started.");
        }
        return new Result(true, false, "Admitted. Journey is IN_PROGRESS.");
    }

    public static Result exit(Snapshot snapshot, LocalDateTime now) {
        if (snapshot == null || !snapshot.found()) {
            return new Result(false, false, "Ticket not found.");
        }
        if (now == null) {
            throw new IllegalArgumentException("A clock instant is required.");
        }
        String ticket = TicketValidityService.displayStatus(
                snapshot.ticketStatus(), snapshot.bookedAt(), snapshot.expiresAt(), now);
        if ("CANCELLED".equals(ticket)) {
            return new Result(false, false, "Ticket cancelled.");
        }
        if ("COMPLETED".equalsIgnoreCase(snapshot.journeyStatus())
                || snapshot.completedAt() != null) {
            return new Result(false, false, "Already completed.");
        }
        if (!"USED".equals(ticket)) {
            return new Result(false, false, "Exit requires an admitted ticket.");
        }
        if (!"IN_PROGRESS".equalsIgnoreCase(snapshot.journeyStatus())
                || snapshot.startedAt() == null) {
            return new Result(false, false, "Entry has not been recorded for this journey.");
        }
        if (now.isBefore(snapshot.startedAt())) {
            return new Result(false, false, "Completion time cannot precede the entry time.");
        }
        return new Result(false, true, "Exit recorded. Journey is COMPLETED.");
    }
}
