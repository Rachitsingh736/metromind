package com.metromind.service;

import java.math.BigDecimal;

/**
 * Shared booking checks. The fare rule is an academic demo formula,
 * not an official Delhi Metro fare.
 */
public final class BookingPolicy {

    public static final String DEMO_FARE_NOTE =
            "MetroMind demo fare is Rs 10 plus Rs 5 per started kilometre. "
                    + "It is not an official Delhi Metro fare.";

    public static final String CANCELLATION_NOTE =
            "Cancelling within 30 minutes of the stored booking time credits 80 percent "
                    + "of the fare to the same passenger's MetroCard. After 30 minutes the "
                    + "ticket can still be cancelled until it expires, but the refund is ₹0.00. "
                    + "This is an academic simulation, not a bank transfer.";

    private BookingPolicy() {
    }

    public static void requireBookable(String journeyStatus, int activeTicketCount) {
        if (!"PLANNED".equals(journeyStatus)) {
            throw new IllegalArgumentException(
                    "Only a planned journey can be booked.");
        }
        if (activeTicketCount > 0) {
            throw new IllegalArgumentException(
                    "This journey already has a ticket. "
                    + "Cancelled and used tickets also block a second booking. "
                    + "Plan a new journey to travel again.");
        }
    }

    public static void requireAuthoritativeFare(
            BigDecimal supplied,
            BigDecimal computed) {

        if (supplied == null || computed == null) {
            throw new IllegalArgumentException(
                    "Fare must be calculated by the demo fare rules.");
        }
        if (supplied.compareTo(computed) != 0) {
            throw new IllegalArgumentException(
                    "The quoted fare does not match the demo fare for this journey.");
        }
    }
}
