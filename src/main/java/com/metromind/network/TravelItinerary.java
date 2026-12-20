package com.metromind.network;

import java.util.List;

public record TravelItinerary(
        String summary,
        String preference,
        int hops,
        int interchanges,
        int durationSeconds,
        double academicKm,
        List<String> lines,
        List<String> transferStations,
        List<Integer> stationIds,
        List<String> stationNames,
        List<String> segmentLineCodes) {

    public int routeTypeStops() {
        return hops;
    }

    public String signature() {
        return stationIds + "|" + segmentLineCodes;
    }

    public String friendlyPreference() {
        return switch (preference == null ? "" : preference) {
            case "SHORTEST" -> "Fewest Stops";
            case "MIN_INTERCHANGE" -> "Minimum Line Changes";
            case "FASTEST" -> "Fastest Estimated";
            default -> "Recommended";
        };
    }
}
