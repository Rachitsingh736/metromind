package com.metromind.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class DisplayIdsTest {

    @Test
    void formatsKnownEntityTypesWithoutChangingKeys() {
        assertEquals("USR-000006", DisplayIds.user(6));
        assertEquals("PSG-000003", DisplayIds.passenger(3));
        assertEquals("STN-000001", DisplayIds.station(1));
        assertEquals("RTE-000002", DisplayIds.route(2));
        assertEquals("TRN-000001", DisplayIds.train(1));
        assertEquals("JRN-000008", DisplayIds.journey(8));
    }

    @Test
    void rejectsInvalidValuesSafely() {
        assertEquals("—", DisplayIds.user(0));
        assertEquals("—", DisplayIds.passenger(-4));
        assertEquals("—", DisplayIds.format(" ", 1));
    }

    @Test
    void parsesFormattedOrRawPositiveIds() {
        assertEquals(6, DisplayIds.parse("USR-000006"));
        assertEquals(3, DisplayIds.parse("3"));
        assertNull(DisplayIds.parse("abc"));
        assertNull(DisplayIds.parse("USR-000000"));
    }
}
