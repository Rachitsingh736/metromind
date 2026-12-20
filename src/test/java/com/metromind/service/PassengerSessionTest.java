package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PassengerSessionTest {

    @Test
    void accountIdAndPassengerIdCanDiffer() {
        PassengerSession session = new PassengerSession(5, 2);

        assertEquals(5, session.userId());
        assertEquals(2, session.passengerId());
        session.requireOwns(2, "ticket");
    }

    @Test
    void rejectsAnotherPassengersRecord() {
        PassengerSession session = new PassengerSession(5, 2);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> session.requireOwns(9, "ticket"));

        assertEquals(
                "This ticket belongs to another passenger.",
                error.getMessage());
    }

    @Test
    void rejectsNonPositiveIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new PassengerSession(0, 2));
        assertThrows(IllegalArgumentException.class,
                () -> new PassengerSession(4, -1));
    }

    @Test
    void keepsDisplayNameSeparateFromAccountId() {
        PassengerSession session = new PassengerSession(
                6, 3, "Rachit_singh736", "Rachit Singh", "PASSENGER");
        assertEquals(6, session.userId());
        assertEquals(3, session.passengerId());
        assertEquals("Rachit Singh", session.displayName());
        assertEquals("PASSENGER", session.role());
    }
}
