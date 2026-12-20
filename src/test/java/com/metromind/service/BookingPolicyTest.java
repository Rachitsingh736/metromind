package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class BookingPolicyTest {

    private final FareService fareService = new FareService();

    @Test
    void acceptsTheDemoFareForAReverseDistance() {
        BigDecimal fare = fareService.calculateFare(4.2);

        assertDoesNotThrow(() -> BookingPolicy.requireAuthoritativeFare(
                fare, fareService.calculateFare(4.2)));
        assertDoesNotThrow(() -> BookingPolicy.requireBookable("PLANNED", 0));
    }

    @Test
    void rejectsAFareThatDoesNotMatchTheDemoRule() {
        BigDecimal quotedSlab = new BigDecimal("15.00");
        BigDecimal demoFare = fareService.calculateFare(4.2);

        assertThrows(IllegalArgumentException.class,
                () -> BookingPolicy.requireAuthoritativeFare(quotedSlab, demoFare));
    }

    @Test
    void rejectsASecondTicketIncludingCancelledHistory() {
        assertThrows(IllegalArgumentException.class,
                () -> BookingPolicy.requireBookable("PLANNED", 1));
        assertThrows(IllegalArgumentException.class,
                () -> BookingPolicy.requireBookable("COMPLETED", 0));
    }
}
