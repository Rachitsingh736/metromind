package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class JourneyLifecycleTest {

    private final LocalDateTime booked = LocalDateTime.of(2026, 11, 17, 9, 0);
    private final LocalDateTime expires = booked.plusMinutes(150);

    @Test
    void plannedBookingDoesNotStartOrComplete() {
        JourneyLifecycle.Result admit = JourneyLifecycle.admit(planned("BOOKED"), booked.plusMinutes(10));
        assertTrue(admit.writeEntry());
        assertFalse(admit.writeExit());
        JourneyLifecycle.Result exit = JourneyLifecycle.exit(planned("BOOKED"), booked.plusMinutes(10));
        assertFalse(exit.writeExit());
        assertEquals("Exit requires an admitted ticket.", exit.message());
    }

    @Test
    void entryThenExitRecordsEachTimestampOnce() {
        JourneyLifecycle.Result again = JourneyLifecycle.admit(started(), booked.plusMinutes(20));
        assertFalse(again.writeEntry());
        assertEquals("Already admitted.", again.message());
        JourneyLifecycle.Result exit = JourneyLifecycle.exit(started(), booked.plusMinutes(40));
        assertTrue(exit.writeExit());
        JourneyLifecycle.Result secondExit = JourneyLifecycle.exit(completed(), booked.plusMinutes(50));
        assertFalse(secondExit.writeExit());
        assertEquals("Already completed.", secondExit.message());
    }

    @Test
    void expiryAndCancellationDoNotCompleteTheJourney() {
        LocalDateTime at149 = booked.plusMinutes(149).plusSeconds(59);
        LocalDateTime at150 = booked.plusMinutes(150);
        assertTrue(JourneyLifecycle.admit(planned("BOOKED"), at149).writeEntry());
        JourneyLifecycle.Result expired = JourneyLifecycle.admit(planned("BOOKED"), at150);
        assertFalse(expired.writeEntry());
        assertEquals("Ticket expired.", expired.message());
        assertFalse(JourneyLifecycle.admit(planned("BOOKED"), at150.plusMinutes(1)).writeEntry());
        JourneyLifecycle.Result cancelled = JourneyLifecycle.admit(planned("CANCELLED"), booked.plusMinutes(5));
        assertFalse(cancelled.writeEntry());
        assertFalse(cancelled.writeExit());
        assertEquals("Ticket cancelled.", cancelled.message());
        assertFalse(JourneyLifecycle.exit(planned("EXPIRED"), at150).writeExit());
    }

    @Test
    void admittedJourneyCanExitAfterTheBookingWindowWithoutANewStart() {
        JourneyLifecycle.Result exit = JourneyLifecycle.exit(started(), expires.plusHours(2));
        assertTrue(exit.writeExit());
        JourneyLifecycle.Snapshot historicalUsed = new JourneyLifecycle.Snapshot(
                true, "USED", "PLANNED", booked, expires, null, null);
        JourneyLifecycle.Result blocked = JourneyLifecycle.exit(historicalUsed, booked.plusMinutes(30));
        assertFalse(blocked.writeExit());
        assertEquals("Entry has not been recorded for this journey.", blocked.message());
        JourneyLifecycle.Result early = JourneyLifecycle.exit(
                started(), booked.plusMinutes(15).minusSeconds(1));
        assertFalse(early.writeExit());
        assertEquals("Completion time cannot precede the entry time.", early.message());
    }

    private JourneyLifecycle.Snapshot planned(String ticketStatus) {
        return new JourneyLifecycle.Snapshot(
                true, ticketStatus, "PLANNED", booked, expires, null, null);
    }

    private JourneyLifecycle.Snapshot started() {
        return new JourneyLifecycle.Snapshot(
                true, "USED", "IN_PROGRESS", booked, expires, booked.plusMinutes(15), null);
    }

    private JourneyLifecycle.Snapshot completed() {
        return new JourneyLifecycle.Snapshot(
                true, "USED", "COMPLETED", booked, expires,
                booked.plusMinutes(15), booked.plusMinutes(40));
    }
}
