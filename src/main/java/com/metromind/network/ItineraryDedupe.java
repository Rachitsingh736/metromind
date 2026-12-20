package com.metromind.network;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ItineraryDedupe {

    private ItineraryDedupe() {
    }

    public static List<TravelItinerary> uniquePhysical(List<TravelItinerary> candidates) {
        Map<String, TravelItinerary> unique = new LinkedHashMap<>();
        if (candidates == null) {
            return List.of();
        }
        for (TravelItinerary itinerary : candidates) {
            if (itinerary == null || itinerary.stationIds() == null || itinerary.stationIds().isEmpty()) {
                continue;
            }
            unique.putIfAbsent(itinerary.signature(), itinerary);
        }
        return new ArrayList<>(unique.values());
    }
}
