package com.metromind.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.sql.Timestamp;
import java.util.Locale;

public final class DateFormats {

    public static final java.time.ZoneId ZONE = java.time.ZoneId.of("Asia/Kolkata");

    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private static final DateTimeFormatter JOURNEY =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

    private DateFormats() {
    }

    public static String dateTime(LocalDateTime value) {
        if (value == null) {
            return "—";
        }
        return value.format(DISPLAY);
    }

    public static String dateTime(Timestamp value) {
        if (value == null) {
            return "—";
        }
        return dateTime(value.toLocalDateTime());
    }

    /** Journey gate times, for example 17 Nov 2026, 09:35 AM. */
    public static String journeyTime(LocalDateTime value) {
        if (value == null) {
            return "—";
        }
        return value.format(JOURNEY);
    }

    public static String journeyTime(Timestamp value) {
        if (value == null) {
            return "—";
        }
        return journeyTime(value.toLocalDateTime());
    }
}
