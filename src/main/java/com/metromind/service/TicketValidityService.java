package com.metromind.service;

import java.time.LocalDateTime;

/**
 * Academic MetroMind ticket validity: 150 minutes from booked_at.
 * Not an official Delhi Metro rule. Boundary: valid while now &lt; expires_at.
 */
public final class TicketValidityService {

    public static final int VALIDITY_MINUTES = 150;

    private TicketValidityService() {
    }

    public static LocalDateTime expiresAt(LocalDateTime bookedAt) {
        if (bookedAt == null) {
            return null;
        }
        return bookedAt.plusMinutes(VALIDITY_MINUTES);
    }

    public static boolean deadlinePassed(
            LocalDateTime bookedAt,
            LocalDateTime expiresAt,
            LocalDateTime now) {

        if (now == null) {
            throw new IllegalArgumentException("A clock instant is required.");
        }
        LocalDateTime deadline = expiresAt != null ? expiresAt : expiresAt(bookedAt);
        if (deadline == null) {
            return false;
        }
        return !now.isBefore(deadline);
    }

    public static boolean eligibleForEntry(
            String storedStatus,
            LocalDateTime bookedAt,
            LocalDateTime expiresAt,
            LocalDateTime now) {

        return "BOOKED".equalsIgnoreCase(storedStatus)
                && !deadlinePassed(bookedAt, expiresAt, now);
    }

    public static String displayStatus(
            String storedStatus,
            LocalDateTime bookedAt,
            LocalDateTime expiresAt,
            LocalDateTime now) {

        if ("USED".equalsIgnoreCase(storedStatus)
                || "CANCELLED".equalsIgnoreCase(storedStatus)
                || "EXPIRED".equalsIgnoreCase(storedStatus)) {
            return storedStatus.toUpperCase();
        }
        if ("BOOKED".equalsIgnoreCase(storedStatus)
                && deadlinePassed(bookedAt, expiresAt, now)) {
            return "EXPIRED";
        }
        return storedStatus == null ? "" : storedStatus;
    }

    public static String validityNote(
            String storedStatus,
            LocalDateTime bookedAt,
            LocalDateTime expiresAt,
            LocalDateTime now) {

        String display = displayStatus(storedStatus, bookedAt, expiresAt, now);
        LocalDateTime deadline = expiresAt != null ? expiresAt : expiresAt(bookedAt);
        return switch (display) {
            case "USED" -> "Ticket used — cannot be used again.";
            case "CANCELLED" -> "Cancelled — not valid for travel.";
            case "EXPIRED" -> "Expired — this ticket can no longer be used.";
            case "BOOKED" -> deadline == null
                    ? "Valid (BOOKED)."
                    : "Valid until " + deadline + " (150 minutes from booking).";
            default -> "Status: " + display;
        };
    }
}
