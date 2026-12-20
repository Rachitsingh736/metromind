package com.metromind.util;

/**
 * Presentation-only identifiers. Never used as database keys.
 */
public final class DisplayIds {

    private DisplayIds() {
    }

    public static String user(int id) {
        return format("USR", id);
    }

    public static String passenger(int id) {
        return format("PSG", id);
    }

    public static String station(int id) {
        return format("STN", id);
    }

    public static String route(int id) {
        return format("RTE", id);
    }

    public static String train(int id) {
        return format("TRN", id);
    }

    public static String journey(int id) {
        return format("JRN", id);
    }

    public static String format(String prefix, int id) {
        if (prefix == null || prefix.isBlank() || id <= 0) {
            return "—";
        }
        return prefix + "-" + String.format("%06d", id);
    }

    public static Integer parse(String formatted) {
        if (formatted == null) {
            return null;
        }
        String value = formatted.trim().toUpperCase();
        int dash = value.lastIndexOf('-');
        String digits = dash >= 0 ? value.substring(dash + 1) : value;
        try {
            int id = Integer.parseInt(digits);
            return id > 0 ? id : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
