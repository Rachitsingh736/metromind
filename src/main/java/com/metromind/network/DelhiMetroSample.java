package com.metromind.network;

import java.util.List;
import java.util.Map;

/**
 * Partial Delhi Metro corridors for academic demonstration.
 * Sequences verified against publicly documented Line 3 / Line 8 stop order
 * for the listed segments. Not live DMRC operations.
 */
public final class DelhiMetroSample {

    public static final String BLUE_CODE = "BLUE";
    public static final String MAGENTA_CODE = "MAGENTA";
    public static final String BLUE_COLOR = "#2478D4";
    public static final String MAGENTA_COLOR = "#BA2E91";
    public static final String INTERCHANGE = "Botanical Garden";

    public static final List<String> BLUE_STOPS = List.of(
            "Yamuna Bank",
            "Akshardham",
            "Mayur Vihar Phase 1",
            "Mayur Vihar Extension",
            "New Ashok Nagar",
            "Noida Sector 15",
            "Noida Sector 16",
            "Noida Sector 18",
            "Botanical Garden",
            "Golf Course",
            "Noida City Centre",
            "Noida Sector 34");

    public static final List<String> MAGENTA_STOPS = List.of(
            "Kalkaji Mandir",
            "Okhla NSIC",
            "Sukhdev Vihar",
            "Jamia Millia Islamia",
            "Okhla Vihar",
            "Jasola Vihar Shaheen Bagh",
            "Kalindi Kunj",
            "Okhla Bird Sanctuary",
            "Botanical Garden");

    private static final Map<String, String> CODES = Map.ofEntries(
            Map.entry("Yamuna Bank", "YBNK"),
            Map.entry("Akshardham", "AKSH"),
            Map.entry("Mayur Vihar Phase 1", "MVP1"),
            Map.entry("Mayur Vihar Extension", "MVEX"),
            Map.entry("New Ashok Nagar", "NASH"),
            Map.entry("Noida Sector 15", "NS15"),
            Map.entry("Noida Sector 16", "NS16"),
            Map.entry("Noida Sector 18", "NS18"),
            Map.entry("Botanical Garden", "BTGD"),
            Map.entry("Golf Course", "GOLF"),
            Map.entry("Noida City Centre", "NCCT"),
            Map.entry("Noida Sector 34", "NS34"),
            Map.entry("Kalkaji Mandir", "KLKJ"),
            Map.entry("Okhla NSIC", "ONSC"),
            Map.entry("Sukhdev Vihar", "SKDV"),
            Map.entry("Jamia Millia Islamia", "JAMI"),
            Map.entry("Okhla Vihar", "OKVH"),
            Map.entry("Jasola Vihar Shaheen Bagh", "JVSB"),
            Map.entry("Kalindi Kunj", "KLND"),
            Map.entry("Okhla Bird Sanctuary", "OKBS"));

    private DelhiMetroSample() {
    }

    public static String code(String stationName) {
        String code = CODES.get(stationName);
        if (code == null || code.length() > 10) {
            throw new IllegalArgumentException("No station code for " + stationName);
        }
        return code;
    }
}
