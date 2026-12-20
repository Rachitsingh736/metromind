package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/**
 * Locks the current academic demo fare: 10 base + 5 per started kilometre.
 * These amounts are project rules, not official Delhi Metro fares.
 */
class FareServiceTest {

    private final FareService fareService = new FareService();

    @Test
    void chargesBaseFarePlusFiveRupeesPerStartedKilometre() {
        assertEquals(new BigDecimal("15.00"), fareService.calculateFare(0.1));
        assertEquals(new BigDecimal("25.00"), fareService.calculateFare(3.0));
        assertEquals(new BigDecimal("30.00"), fareService.calculateFare(3.01));
    }

    @Test
    void rejectsNonPositiveOrNonFiniteDistance() {
        assertThrows(IllegalArgumentException.class,
                () -> fareService.calculateFare(0));
        assertThrows(IllegalArgumentException.class,
                () -> fareService.calculateFare(-2));
        assertThrows(IllegalArgumentException.class,
                () -> fareService.calculateFare(Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> fareService.calculateFare(Double.POSITIVE_INFINITY));
    }
}
