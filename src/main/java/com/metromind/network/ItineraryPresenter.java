package com.metromind.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ItineraryPresenter {

    private ItineraryPresenter() {
    }

    public static List<String> steps(TravelItinerary itinerary, NetworkGraph graph) {
        List<String> steps = new ArrayList<>();
        List<String> names = itinerary.stationNames();
        List<String> hops = itinerary.segmentLineCodes();
        if (names.isEmpty()) {
            return List.of();
        }
        String firstLine = hops.isEmpty() ? "" : graph.lineName(hops.get(0));
        String towards = names.size() > 1 ? names.get(1) : names.get(0);
        steps.add("Board " + firstLine + " at " + names.get(0) + " towards " + lastOnFirstLeg(itinerary, graph) + ".");
        for (int i = 1; i < names.size(); i++) {
            String prevLine = hops.get(i - 1);
            boolean last = i == names.size() - 1;
            boolean transfer = !last && i < hops.size() && !Objects.equals(prevLine, hops.get(i));
            if (transfer) {
                steps.add("Get off at " + names.get(i) + ".");
                steps.add("Change to " + graph.lineName(hops.get(i))
                        + " at " + names.get(i) + ".");
            } else if (last) {
                steps.add("Get off at " + names.get(i) + " — destination.");
            }
        }
        if (towards.equals(names.get(0))) {
            steps.add(0, "Board at " + names.get(0) + ".");
        }
        return List.copyOf(steps);
    }

    public static String lastOnFirstLeg(TravelItinerary itinerary, NetworkGraph graph) {
        List<String> hops = itinerary.segmentLineCodes();
        List<String> names = itinerary.stationNames();
        if (hops.isEmpty()) {
            return names.get(names.size() - 1);
        }
        String first = hops.get(0);
        for (int i = 0; i < hops.size(); i++) {
            if (!Objects.equals(hops.get(i), first)) {
                return names.get(i);
            }
        }
        return names.get(names.size() - 1);
    }

    public static String durationLabel(int seconds) {
        int minutes = Math.max(1, (int) Math.round(seconds / 60.0));
        return minutes + " min (academic estimate)";
    }

    public enum StopRole {
        START, VIA, INTERCHANGE, DESTINATION
    }

    public record StopMark(
            int sequence,
            String stationName,
            String lineCode,
            String lineName,
            String lineColor,
            StopRole role,
            String arrivingLineName,
            String departingLineName) {
    }

    public record Leg(
            String lineCode,
            String lineName,
            String lineColor,
            String towardsStation,
            List<String> stations) {
    }

    public record Guide(
            List<StopMark> stops,
            List<Leg> legs,
            List<String> narrative) {
    }

    /**
     * Groups consecutive same-line hops into travel legs and marks interchange stations once.
     */
    public static Guide guide(TravelItinerary itinerary, NetworkGraph graph) {
        List<String> names = itinerary.stationNames();
        List<String> hops = itinerary.segmentLineCodes();
        if (names.isEmpty()) {
            return new Guide(List.of(), List.of(), List.of());
        }
        List<StopMark> stops = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            String arriving = i == 0 ? null : hops.get(i - 1);
            String departing = i == names.size() - 1 ? null : hops.get(i);
            StopRole role;
            if (i == 0) {
                role = StopRole.START;
            } else if (i == names.size() - 1) {
                role = StopRole.DESTINATION;
            } else if (!Objects.equals(arriving, departing)) {
                role = StopRole.INTERCHANGE;
            } else {
                role = StopRole.VIA;
            }
            String lineCode = arriving != null ? arriving : departing;
            stops.add(new StopMark(
                    i + 1,
                    names.get(i),
                    lineCode,
                    graph.lineName(lineCode),
                    graph.lineColor(lineCode),
                    role,
                    arriving == null ? null : graph.lineName(arriving),
                    departing == null ? null : graph.lineName(departing)));
        }
        List<Leg> legs = new ArrayList<>();
        if (!hops.isEmpty()) {
            String current = hops.get(0);
            List<String> onLeg = new ArrayList<>();
            onLeg.add(names.get(0));
            for (int i = 0; i < hops.size(); i++) {
                if (!Objects.equals(hops.get(i), current)) {
                    legs.add(new Leg(
                            current,
                            graph.lineName(current),
                            graph.lineColor(current),
                            names.get(i),
                            List.copyOf(onLeg)));
                    current = hops.get(i);
                    onLeg = new ArrayList<>();
                    onLeg.add(names.get(i));
                }
                onLeg.add(names.get(i + 1));
            }
            legs.add(new Leg(
                    current,
                    graph.lineName(current),
                    graph.lineColor(current),
                    names.get(names.size() - 1),
                    List.copyOf(onLeg)));
        }
        List<String> narrative = new ArrayList<>();
        for (int i = 0; i < legs.size(); i++) {
            Leg leg = legs.get(i);
            narrative.add("Board " + leg.lineName() + " at " + leg.stations().get(0)
                    + ". Travel on the " + leg.lineName() + " towards " + leg.towardsStation() + ".");
            if (i < legs.size() - 1) {
                Leg next = legs.get(i + 1);
                narrative.add("Get off at " + next.stations().get(0)
                        + ". Change from " + leg.lineName() + " to " + next.lineName() + ".");
            } else {
                narrative.add("Get off at " + leg.towardsStation() + " — destination. Exit the train.");
            }
        }
        return new Guide(List.copyOf(stops), List.copyOf(legs), List.copyOf(narrative));
    }
}
