package com.metromind.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Academic cancellation rule: 80 percent of the fare is credited back
 * when cancellation_time is not after booked_at plus 30 minutes.
 * This is not a bank transfer.
 */
public final class RefundRules {

    public static final int WINDOW_MINUTES = 30;

    private static final BigDecimal REFUND_RATE = new BigDecimal("0.80");

    private RefundRules() {
    }

    public static BigDecimal refundAmount(BigDecimal fare) {
        if (fare == null || fare.signum() < 0) {
            throw new IllegalArgumentException("Fare is required.");
        }
        return fare.multiply(REFUND_RATE).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal cancellationCharge(BigDecimal fare) {
        return fare.setScale(2, RoundingMode.HALF_UP).subtract(refundAmount(fare));
    }

    public static boolean withinWindow(LocalDateTime bookedAt, LocalDateTime cancelledAt) {
        if (bookedAt == null || cancelledAt == null) {
            return false;
        }
        // MySQL TIMESTAMP stores whole seconds and can round the booking instant
        // up, so a cancellation a fraction of a second earlier still qualifies.
        LocalDateTime booked = bookedAt.withNano(0);
        LocalDateTime cancelled = cancelledAt.withNano(0);
        return !cancelled.isAfter(booked.plusMinutes(WINDOW_MINUTES));
    }

    public static boolean withinWindow(LocalDateTime bookedAt, Clock clock) {
        return withinWindow(bookedAt, LocalDateTime.now(clock));
    }

    /**
     * REFUND credits 80 percent. NO_REFUND still cancels the ticket.
     * REJECT leaves the ticket unchanged.
     */
    public static Outcome decide(
            String storedStatus,
            LocalDateTime bookedAt,
            LocalDateTime expiresAt,
            LocalDateTime now,
            boolean refundAlreadyRecorded) {

        if (refundAlreadyRecorded) {
            return Outcome.REJECT;
        }
        String shown = TicketValidityService.displayStatus(storedStatus, bookedAt, expiresAt, now);
        if (!"BOOKED".equals(shown)) {
            return Outcome.REJECT;
        }
        return withinWindow(bookedAt, now) ? Outcome.REFUND : Outcome.NO_REFUND;
    }

    /**
     * Historical CANCELLED rows have no cancellation timestamp in this database.
     * A missing time is manual review, never an assumed refund.
     */
    public static String historicalRecovery(boolean cancellationTimeKnown, boolean refundAlreadyRecorded) {
        if (refundAlreadyRecorded) {
            return "ALREADY_RECORDED";
        }
        if (!cancellationTimeKnown) {
            return "MANUAL_REVIEW";
        }
        return "APPLY_RULES";
    }

    public static String elapsedLabel(LocalDateTime bookedAt, LocalDateTime cancelledAt) {
        if (bookedAt == null || cancelledAt == null) {
            return "Unavailable";
        }
        if (cancelledAt.isBefore(bookedAt)) {
            return "0 minutes";
        }
        long seconds = Duration.between(bookedAt, cancelledAt).getSeconds();
        long minutes = seconds / 60;
        long remainder = seconds % 60;
        if (remainder == 0) {
            return minutes + (minutes == 1 ? " minute" : " minutes");
        }
        return minutes + (minutes == 1 ? " minute " : " minutes ")
                + remainder + (remainder == 1 ? " second" : " seconds");
    }

    public enum Outcome {
        REFUND,
        NO_REFUND,
        REJECT
    }
}
