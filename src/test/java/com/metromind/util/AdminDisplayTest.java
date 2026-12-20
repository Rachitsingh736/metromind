package com.metromind.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class AdminDisplayTest {

    @Test
    void doesNotDuplicateTheWordAdmin() {
        assertEquals("Admin123 · Administrator",
                AdminDisplay.sessionCaption("Admin123"));
        assertEquals("Administrator", AdminDisplay.sessionCaption(" "));
    }

    @Test
    void formatsRupeesWithTwoDecimals() {
        assertEquals("₹0.00", AdminDisplay.rupees(null));
        assertEquals("₹10.50", AdminDisplay.rupees(new BigDecimal("10.5")));
    }

    @Test
    void ledgerSignShowsCreditsAndDebitsWithoutChangingStoredAmounts() {
        assertEquals("+₹80.00", AdminDisplay.ledgerAmount("REFUND", new BigDecimal("80.00")));
        assertEquals("+₹1000.00", AdminDisplay.ledgerAmount("RECHARGE", new BigDecimal("1000")));
        assertEquals("-₹40.00", AdminDisplay.ledgerAmount("FARE_DEDUCTION", new BigDecimal("40.00")));
    }
}
