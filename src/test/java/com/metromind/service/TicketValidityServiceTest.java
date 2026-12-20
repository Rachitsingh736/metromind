package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class TicketValidityServiceTest {

    private final LocalDateTime booked = LocalDateTime.of(2026, 11, 11, 10, 0, 0);

    @Test
    void validImmediatelyAndAt149Minutes() {
        LocalDateTime expires = TicketValidityService.expiresAt(booked);
        assertTrue(TicketValidityService.eligibleForEntry("BOOKED", booked, expires, booked));
        assertTrue(TicketValidityService.eligibleForEntry(
                "BOOKED", booked, expires, booked.plusMinutes(149).plusSeconds(59)));
    }

    @Test
    void invalidAtExactly150MinutesAndAfter() {
        LocalDateTime expires = TicketValidityService.expiresAt(booked);
        assertFalse(TicketValidityService.eligibleForEntry("BOOKED", booked, expires, booked.plusMinutes(150)));
        assertFalse(TicketValidityService.eligibleForEntry("BOOKED", booked, expires, booked.plusMinutes(180)));
    }

    @Test
    void usedAndCancelledStayHistorical() {
        LocalDateTime expires = TicketValidityService.expiresAt(booked);
        LocalDateTime later = booked.plusHours(5);
        assertEquals("USED", TicketValidityService.displayStatus("USED", booked, expires, later));
        assertEquals("CANCELLED", TicketValidityService.displayStatus("CANCELLED", booked, expires, later));
        assertEquals("EXPIRED", TicketValidityService.displayStatus("BOOKED", booked, expires, later));
        assertFalse(TicketValidityService.eligibleForEntry("USED", booked, expires, booked.plusMinutes(1)));
    }
}
