package com.metromind.network;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class NetworkGraph {

    public record Neighbor(int stationId, String lineCode, int travelSeconds, int dwellSeconds) {
    }

    private final Map<Integer, String> names = new HashMap<>();
    private final Map<Integer, String> status = new HashMap<>();
    private final Map<Integer, List<String>> linesAtStation = new HashMap<>();
    private final Map<String, List<Integer>> orderedStops = new LinkedHashMap<>();
    private final Map<String, String> lineNames = new HashMap<>();
    private final Map<String, String> lineColors = new HashMap<>();
    private final Map<Integer, List<Neighbor>> neighbors = new HashMap<>();

    public void addStop(LineStop stop) {
        names.put(stop.stationId(), stop.stationName());
        status.put(stop.stationId(), stop.stationStatus());
        linesAtStation.computeIfAbsent(stop.stationId(), key -> new ArrayList<>());
        if (!linesAtStation.get(stop.stationId()).contains(stop.lineCode())) {
            linesAtStation.get(stop.stationId()).add(stop.lineCode());
        }
        orderedStops.computeIfAbsent(stop.lineCode(), key -> new ArrayList<>());
        List<Integer> ordered = orderedStops.get(stop.lineCode());
        while (ordered.size() < stop.stopOrder()) {
            ordered.add(null);
        }
        if (stop.stopOrder() <= ordered.size()) {
            ordered.set(stop.stopOrder() - 1, stop.stationId());
        } else {
            ordered.add(stop.stationId());
        }
        lineNames.put(stop.lineCode(), stop.lineName());
        if (stop.displayColor() != null) {
            lineColors.put(stop.lineCode(), stop.displayColor());
        }
    }

    public void connectLine(String lineCode, List<LineStop> stops) {
        LineStop previous = null;
        for (LineStop stop : stops.stream()
                .sorted((a, b) -> Integer.compare(a.stopOrder(), b.stopOrder()))
                .toList()) {
            addStop(stop);
            if (previous != null && openOnLine(previous) && openOnLine(stop)) {
                int travel = Math.max(0, stop.travelSecondsFromPrevious());
                int dwell = Math.max(0, previous.dwellSeconds());
                neighbors.computeIfAbsent(previous.stationId(), key -> new ArrayList<>())
                        .add(new Neighbor(stop.stationId(), lineCode, travel, dwell));
                neighbors.computeIfAbsent(stop.stationId(), key -> new ArrayList<>())
                        .add(new Neighbor(previous.stationId(), lineCode, travel, dwell));
            }
            previous = stop;
        }
    }

    private static boolean openOnLine(LineStop stop) {
        String lineStop = stop.stopStatus();
        if (lineStop != null && !"OPERATIONAL".equalsIgnoreCase(lineStop)) {
            return false;
        }
        return "OPERATIONAL".equalsIgnoreCase(stop.stationStatus());
    }

    public boolean isOperational(int stationId) {
        return "OPERATIONAL".equalsIgnoreCase(status.get(stationId));
    }

    public String name(int stationId) {
        return names.getOrDefault(stationId, "Station " + stationId);
    }

    public List<String> lines(int stationId) {
        return List.copyOf(linesAtStation.getOrDefault(stationId, List.of()));
    }

    public String lineName(String lineCode) {
        return lineNames.getOrDefault(lineCode, lineCode);
    }

    public List<Neighbor> neighbors(int stationId) {
        return neighbors.getOrDefault(stationId, List.of());
    }

    public boolean containsStation(int stationId) {
        return names.containsKey(stationId);
    }

    public String lineColor(String lineCode) {
        return lineColors.getOrDefault(lineCode, "#10213D");
    }

    public List<String> lineCodes() {
        return List.copyOf(orderedStops.keySet());
    }

    public List<Integer> orderedStationIds(String lineCode) {
        List<Integer> raw = orderedStops.getOrDefault(lineCode, List.of());
        List<Integer> clean = new ArrayList<>();
        for (Integer id : raw) {
            if (id != null) {
                clean.add(id);
            }
        }
        return List.copyOf(clean);
    }

    public List<Integer> interchangeStations() {
        List<Integer> ids = new ArrayList<>();
        for (Map.Entry<Integer, List<String>> entry : linesAtStation.entrySet()) {
            if (entry.getValue().size() > 1) {
                ids.add(entry.getKey());
            }
        }
        return ids;
    }

    @Override
    public int hashCode() {
        return Objects.hash(names.keySet());
    }
}
