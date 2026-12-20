package com.metromind.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.PriorityQueue;

public final class DijkstraRoutePlanner implements RoutePlanner {

    public enum Mode {
        SHORTEST, MIN_INTERCHANGE, FASTEST
    }

    public static final int TRANSFER_SECONDS = 120;
    public static final double ACADEMIC_KM_PER_HOP = 1.5;

    private final Mode mode;

    public DijkstraRoutePlanner(Mode mode) {
        this.mode = mode;
    }

    @Override
    public String preference() {
        return mode.name();
    }

    @Override
    public Optional<TravelItinerary> plan(
            NetworkGraph graph,
            int sourceStationId,
            int destinationStationId) {

        if (sourceStationId == destinationStationId) {
            throw new IllegalArgumentException("Source and destination must differ.");
        }
        if (!graph.containsStation(sourceStationId)
                || !graph.containsStation(destinationStationId)) {
            return Optional.empty();
        }
        if (!graph.isOperational(sourceStationId) || !graph.isOperational(destinationStationId)) {
            return Optional.empty();
        }

        record Key(int stationId, String line) {
        }
        record Node(Key key, long cost, int hops, int interchanges, int seconds, Key previous) {
        }

        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingLong(Node::cost));
        Map<Key, Node> best = new HashMap<>();

        for (String line : graph.lines(sourceStationId)) {
            Key key = new Key(sourceStationId, line);
            Node node = new Node(key, 0, 0, 0, 0, null);
            queue.add(node);
            best.put(key, node);
        }

        Node goal = null;
        while (!queue.isEmpty()) {
            Node current = queue.poll();
            if (best.get(current.key()) != current) {
                continue;
            }
            if (current.key().stationId() == destinationStationId) {
                goal = current;
                break;
            }
            for (NetworkGraph.Neighbor neighbor : graph.neighbors(current.key().stationId())) {
                if (!graph.isOperational(neighbor.stationId())) {
                    continue;
                }
                boolean sameLine = Objects.equals(current.key().line(), neighbor.lineCode());
                int extraInterchange = sameLine ? 0 : 1;
                int seconds = neighbor.travelSeconds() + neighbor.dwellSeconds();
                if (!sameLine) {
                    seconds += TRANSFER_SECONDS;
                }
                long stepCost = switch (mode) {
                    case SHORTEST -> 1;
                    case MIN_INTERCHANGE -> extraInterchange * 10_000L + 1;
                    case FASTEST -> seconds;
                };
                Key nextKey = new Key(neighbor.stationId(), neighbor.lineCode());
                long nextCost = current.cost() + stepCost;
                Node candidate = new Node(
                        nextKey,
                        nextCost,
                        current.hops() + 1,
                        current.interchanges() + extraInterchange,
                        current.seconds() + seconds,
                        current.key());
                Node previousBest = best.get(nextKey);
                if (previousBest == null || candidate.cost() < previousBest.cost()) {
                    best.put(nextKey, candidate);
                    queue.add(candidate);
                }
            }
        }

        if (goal == null) {
            return Optional.empty();
        }

        List<Integer> ids = new ArrayList<>();
        List<String> usedLines = new ArrayList<>();
        List<String> transfers = new ArrayList<>();
        List<String> hopLines = new ArrayList<>();
        Node cursor = goal;
        ids.add(destinationStationId);
        while (cursor.previous() != null) {
            Node prev = best.get(cursor.previous());
            if (prev == null) {
                break;
            }
            hopLines.add(cursor.key().line());
            if (!Objects.equals(prev.key().line(), cursor.key().line())) {
                transfers.add(graph.name(cursor.previous().stationId()));
            }
            if (!usedLines.contains(cursor.key().line())) {
                usedLines.add(cursor.key().line());
            }
            ids.add(cursor.previous().stationId());
            cursor = prev;
        }
        Collections.reverse(ids);
        Collections.reverse(usedLines);
        Collections.reverse(transfers);
        Collections.reverse(hopLines);
        if (usedLines.isEmpty() && !graph.lines(sourceStationId).isEmpty()) {
            usedLines.add(graph.lines(sourceStationId).get(0));
        }

        List<String> names = ids.stream().map(graph::name).toList();
        List<String> displayLines = usedLines.stream().map(graph::lineName).toList();
        String via = transfers.isEmpty() ? "" : " via " + String.join(", ", transfers);
        String summary = graph.name(sourceStationId)
                + " → "
                + graph.name(destinationStationId)
                + via
                + " · "
                + String.join(" / ", displayLines)
                + " · academic demo";
        return Optional.of(new TravelItinerary(
                summary,
                mode.name(),
                goal.hops(),
                goal.interchanges(),
                Math.max(goal.seconds(), 1),
                goal.hops() * ACADEMIC_KM_PER_HOP,
                displayLines,
                transfers,
                ids,
                names,
                hopLines));
    }
}
