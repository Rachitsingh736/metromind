package com.metromind.network;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class TimetableGenerator {

    public record StopTime(
            int stopOrder,
            String stationName,
            LocalTime arrival,
            LocalTime departure,
            boolean terminal) {
    }

    public List<StopTime> generate(
            List<String> stationNames,
            LocalTime firstDeparture,
            int travelSeconds,
            int dwellSeconds) {

        if (stationNames == null || stationNames.size() < 2) {
            throw new IllegalArgumentException("A service needs at least two stations.");
        }
        if (firstDeparture == null) {
            throw new IllegalArgumentException("First departure is required.");
        }
        List<StopTime> times = new ArrayList<>();
        LocalTime departure = firstDeparture;
        times.add(new StopTime(1, stationNames.get(0), null, departure, false));
        for (int i = 1; i < stationNames.size(); i++) {
            LocalTime arrival = departure.plusSeconds(travelSeconds);
            boolean terminal = i == stationNames.size() - 1;
            LocalTime nextDeparture = terminal ? null : arrival.plusSeconds(dwellSeconds);
            times.add(new StopTime(i + 1, stationNames.get(i), arrival, nextDeparture, terminal));
            if (!terminal) {
                departure = nextDeparture;
            }
        }
        return List.copyOf(times);
    }

    public List<StopTime> generateFromStops(
            List<LineStop> stops,
            LocalTime firstDeparture,
            boolean reverse) {

        if (stops == null || stops.size() < 2) {
            throw new IllegalArgumentException("A service needs at least two stations.");
        }
        if (firstDeparture == null) {
            throw new IllegalArgumentException("First departure is required.");
        }
        List<LineStop> forward = new ArrayList<>(stops);
        List<LineStop> sequence = new ArrayList<>(forward);
        if (reverse) {
            java.util.Collections.reverse(sequence);
        }
        List<StopTime> times = new ArrayList<>();
        LocalTime departure = firstDeparture;
        times.add(new StopTime(1, sequence.get(0).stationName(), null, departure, false));
        for (int i = 1; i < sequence.size(); i++) {
            int travel = reverse
                    ? Math.max(0, forward.get(forward.size() - i).travelSecondsFromPrevious())
                    : Math.max(0, sequence.get(i).travelSecondsFromPrevious());
            int dwell = Math.max(0, sequence.get(i).dwellSeconds());
            LocalTime arrival = departure.plusSeconds(travel);
            boolean terminal = i == sequence.size() - 1;
            LocalTime nextDeparture = terminal ? null : arrival.plusSeconds(dwell);
            times.add(new StopTime(i + 1, sequence.get(i).stationName(), arrival, nextDeparture, terminal));
            if (!terminal) {
                departure = nextDeparture;
            }
        }
        return List.copyOf(times);
    }
}
