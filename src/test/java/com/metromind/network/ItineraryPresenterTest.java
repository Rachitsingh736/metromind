package com.metromind.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ItineraryPresenterTest {

    @Test
    void akshardhamToJamiaMarksBotanicalGardenOnce() {
        Sample sample = sample();
        TravelItinerary itinerary = new DijkstraRoutePlanner(DijkstraRoutePlanner.Mode.FASTEST)
                .plan(sample.graph, sample.ids.get("Akshardham"), sample.ids.get("Jamia Millia Islamia"))
                .orElseThrow();
        ItineraryPresenter.Guide guide = ItineraryPresenter.guide(itinerary, sample.graph);
        long botanical = guide.stops().stream()
                .filter(stop -> "Botanical Garden".equals(stop.stationName()))
                .count();
        assertEquals(1, botanical);
        assertEquals(ItineraryPresenter.StopRole.INTERCHANGE, guide.stops().stream()
                .filter(stop -> "Botanical Garden".equals(stop.stationName()))
                .findFirst()
                .orElseThrow()
                .role());
        assertEquals(2, guide.legs().size());
        assertEquals("Akshardham", guide.stops().get(0).stationName());
        assertEquals(ItineraryPresenter.StopRole.START, guide.stops().get(0).role());
        assertEquals("Jamia Millia Islamia",
                guide.stops().get(guide.stops().size() - 1).stationName());
        assertEquals(itinerary.hops() + 1, guide.stops().size());
        assertTrue(guide.narrative().stream().anyMatch(line -> line.contains("towards Botanical Garden")));
        assertFalse(guide.narrative().isEmpty());
        for (ItineraryPresenter.StopMark stop : guide.stops()) {
            assertFalse(stop.stationName().contains("..."));
        }
    }

    @Test
    void directBlueJourneyHasNoInterchangeLeg() {
        Sample sample = sample();
        TravelItinerary itinerary = new DijkstraRoutePlanner(DijkstraRoutePlanner.Mode.SHORTEST)
                .plan(sample.graph, sample.ids.get("Akshardham"), sample.ids.get("Mayur Vihar Phase 1"))
                .orElseThrow();
        ItineraryPresenter.Guide guide = ItineraryPresenter.guide(itinerary, sample.graph);
        assertEquals(0, itinerary.interchanges());
        assertEquals(1, guide.legs().size());
        assertTrue(guide.stops().stream().noneMatch(stop ->
                stop.role() == ItineraryPresenter.StopRole.INTERCHANGE));
        assertEquals(itinerary.hops(), itinerary.stationNames().size() - 1);
    }

    private static Sample sample() {
        Map<String, Integer> ids = new LinkedHashMap<>();
        int next = 1;
        List<String> names = new ArrayList<>();
        names.addAll(DelhiMetroSample.BLUE_STOPS);
        names.addAll(DelhiMetroSample.MAGENTA_STOPS);
        for (String name : names) {
            ids.putIfAbsent(name, next++);
        }
        NetworkGraph graph = new NetworkGraph();
        graph.connectLine("BLUE", lineStops(ids, DelhiMetroSample.BLUE_STOPS, "BLUE", "Blue Line"));
        graph.connectLine("MAGENTA", lineStops(ids, DelhiMetroSample.MAGENTA_STOPS, "MAGENTA", "Magenta Line"));
        return new Sample(graph, ids);
    }

    private static List<LineStop> lineStops(
            Map<String, Integer> ids,
            List<String> names,
            String code,
            String lineName) {
        List<LineStop> stops = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            stops.add(new LineStop(
                    ids.get(name), name, DelhiMetroSample.code(name), "OPERATIONAL",
                    i + 1, i == 0 ? 0 : 150, 30, code, lineName, "#0072CE", "OPERATIONAL"));
        }
        return stops;
    }

    private record Sample(NetworkGraph graph, Map<String, Integer> ids) {
    }
}
