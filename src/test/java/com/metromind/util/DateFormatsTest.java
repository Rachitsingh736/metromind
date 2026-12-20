package com.metromind.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class DateFormatsTest {

    @Test
    void formatsWithoutFractionalSeconds() {
        String text = DateFormats.dateTime(LocalDateTime.of(2026, 11, 11, 15, 30, 0));
        assertEquals("11 Nov 2026, 15:30", text);
        assertFalse(text.contains(".0"));
    }

    @Test
    void nullBecomesDash() {
        assertEquals("—", DateFormats.dateTime((LocalDateTime) null));
        assertEquals("—", DateFormats.journeyTime((LocalDateTime) null));
    }

    @Test
    void journeyGateTimeUsesKolkataClockLabel() {
        assertEquals("17 Nov 2026, 09:35 AM",
                DateFormats.journeyTime(LocalDateTime.of(2026, 11, 17, 9, 35)));
        assertEquals("Asia/Kolkata", DateFormats.ZONE.getId());
    }
}
