package com.metromind.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class NetworkPlannerTest {

    @Test
    void botanicalGardenIsASingleInterchange() {
        SampleNetwork sample = sample();
        int botanical = sample.ids.get("Botanical Garden");
        assertEquals(2, sample.graph.lines(botanical).size());
        assertEquals(1, sample.graph.interchangeStations().size());
        assertEquals(botanical, sample.graph.interchangeStations().get(0));
    }

    @Test
    void blueLineKeepsDocumentedOrder() {
        assertEquals(12, DelhiMetroSample.BLUE_STOPS.size());
        assertEquals("Yamuna Bank", DelhiMetroSample.BLUE_STOPS.get(0));
        assertEquals("Noida Sector 34", DelhiMetroSample.BLUE_STOPS.get(11));
        assertEquals("BTGD", DelhiMetroSample.code("Botanical Garden"));
        assertFalse(DelhiMetroSample.BLUE_STOPS.contains("Noida Sector 52"));
        assertFalse(DelhiMetroSample.MAGENTA_STOPS.contains("Noida Sector 52"));
        assertThrows(IllegalArgumentException.class, () -> DelhiMetroSample.code("Noida Sector 52"));
    }

    @Test
    void magentaLineKeepsDocumentedOrder() {
        assertEquals(9, DelhiMetroSample.MAGENTA_STOPS.size());
        assertEquals("Kalkaji Mandir", DelhiMetroSample.MAGENTA_STOPS.get(0));
        assertEquals("Botanical Garden", DelhiMetroSample.MAGENTA_STOPS.get(8));
    }

    @Test
    void akshardhamToKalkajiUsesBotanicalGardenTransfer() {
        SampleNetwork sample = sample();
        TravelItinerary itinerary = new DijkstraRoutePlanner(
                DijkstraRoutePlanner.Mode.MIN_INTERCHANGE)
                .plan(sample.graph, sample.ids.get("Akshardham"),
                        sample.ids.get("Kalkaji Mandir"))
                .orElseThrow();
        assertEquals(1, itinerary.interchanges());
        assertTrue(itinerary.transferStations().contains("Botanical Garden"));
        assertTrue(itinerary.stationNames().contains("Akshardham"));
        assertTrue(itinerary.stationNames().contains("Kalkaji Mandir"));
        assertTrue(itinerary.lines().stream().anyMatch(name -> name.contains("Blue")));
        assertTrue(itinerary.lines().stream().anyMatch(name -> name.contains("Magenta")));
    }

    @Test
    void noidaSector18ToOkhlaViharIsOneInterchangeViaBotanicalGarden() {
        SampleNetwork sample = sample();
        TravelItinerary itinerary = new DijkstraRoutePlanner(
                DijkstraRoutePlanner.Mode.MIN_INTERCHANGE)
                .plan(sample.graph, sample.ids.get("Noida Sector 18"),
                        sample.ids.get("Okhla Vihar"))
                .orElseThrow();
        assertEquals(1, itinerary.interchanges());
        assertEquals(5, itinerary.hops());
        assertEquals(List.of(
                "Noida Sector 18",
                "Botanical Garden",
                "Okhla Bird Sanctuary",
                "Kalindi Kunj",
                "Jasola Vihar Shaheen Bagh",
                "Okhla Vihar"), itinerary.stationNames());
        TravelItinerary fastest = new DijkstraRoutePlanner(
                DijkstraRoutePlanner.Mode.FASTEST)
                .plan(sample.graph, sample.ids.get("Noida Sector 18"),
                        sample.ids.get("Okhla Vihar"))
                .orElseThrow();
        assertEquals(itinerary.signature(), fastest.signature());
        assertEquals(1, ItineraryDedupe.uniquePhysical(List.of(itinerary, fastest)).size());
    }

    @Test
    void reverseTravelIsConnected() {
        SampleNetwork sample = sample();
        TravelItinerary itinerary = new DijkstraRoutePlanner(
                DijkstraRoutePlanner.Mode.SHORTEST)
                .plan(sample.graph, sample.ids.get("Noida Sector 34"),
                        sample.ids.get("Yamuna Bank"))
                .orElseThrow();
        assertEquals("Yamuna Bank",
                itinerary.stationNames().get(itinerary.stationNames().size() - 1));
        assertEquals(0, itinerary.interchanges());
    }

    @Test
    void disconnectedStationHasNoRoute() {
        SampleNetwork sample = sample();
        NetworkGraph graph = sample.graph;
        graph.connectLine("ORPHAN", List.of(
                new LineStop(999, "Orphan", "ORPH", "OPERATIONAL", 1, 0, 30,
                        "ORPHAN", "Orphan Line", "#000000", "OPERATIONAL")));
        assertTrue(new DijkstraRoutePlanner(DijkstraRoutePlanner.Mode.SHORTEST)
                .plan(graph, sample.ids.get("Akshardham"), 999)
                .isEmpty());
    }

    private static SampleNetwork sample() {
        Map<String, Integer> ids = new LinkedHashMap<>();
        int next = 1;
        List<String> names = new ArrayList<>();
        names.addAll(DelhiMetroSample.BLUE_STOPS);
        names.addAll(DelhiMetroSample.MAGENTA_STOPS);
        for (String name : names) {
            ids.putIfAbsent(name, next++);
        }
        NetworkGraph graph = new NetworkGraph();
        graph.connectLine("BLUE", stops(ids, DelhiMetroSample.BLUE_STOPS, "BLUE", "Blue Line"));
        graph.connectLine("MAGENTA", stops(ids, DelhiMetroSample.MAGENTA_STOPS, "MAGENTA", "Magenta Line"));
        return new SampleNetwork(graph, ids);
    }

    private static List<LineStop> stops(
            Map<String, Integer> ids,
            List<String> names,
            String code,
            String lineName) {
        List<LineStop> stops = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            stops.add(new LineStop(
                    ids.get(name),
                    name,
                    DelhiMetroSample.code(name),
                    "OPERATIONAL",
                    i + 1,
                    i == 0 ? 0 : 150,
                    30,
                    code,
                    lineName,
                    "#000000",
                    "OPERATIONAL"));
        }
        return stops;
    }

    private record SampleNetwork(NetworkGraph graph, Map<String, Integer> ids) {
    }
}
