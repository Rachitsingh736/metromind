package com.metromind.simulation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Pure movement rules for one route. Closed stops ahead of an operational
 * train are skipped. A train already sitting on a closed stop is halted.
 */
public final class SimulationPlanner {

    public record Plan(
            SimulationOutcome outcome,
            Integer previousStationId,
            String previousStationName,
            Integer currentStationId,
            String currentStationName,
            Integer nextStationId,
            String nextStationName,
            int currentStep,
            int totalStops,
            List<String> skippedStations,
            String message,
            boolean writeMove,
            boolean writeStopped) {
    }

    public Plan plan(List<RouteStop> unorderedStops, Integer currentStationId) {
        if (unorderedStops == null || unorderedStops.isEmpty()) {
            return reject("This route has no stations.");
        }

        List<RouteStop> stops = unorderedStops.stream()
                .sorted(Comparator.comparingInt(RouteStop::stopOrder))
                .toList();

        int total = stops.size();
        RouteStop firstOperational = firstOperational(stops);
        if (firstOperational == null) {
            return reject("No operational station found on this route.");
        }

        if (currentStationId == null) {
            RouteStop next = nextOperationalAfter(stops, firstOperational.stopOrder());
            boolean completed = next == null;
            return new Plan(
                    completed
                            ? SimulationOutcome.ROUTE_COMPLETED
                            : SimulationOutcome.INITIALIZED,
                    null,
                    null,
                    firstOperational.stationId(),
                    firstOperational.stationName(),
                    next == null ? null : next.stationId(),
                    next == null ? null : next.stationName(),
                    indexOf(stops, firstOperational.stationId()) + 1,
                    total,
                    List.of(),
                    completed
                            ? "Route Completed Successfully"
                            : "Train initialized at " + firstOperational.stationName(),
                    true,
                    completed);
        }

        RouteStop current = find(stops, currentStationId);
        if (current == null) {
            return reject("Current station is not on this route.");
        }

        int step = indexOf(stops, current.stationId()) + 1;
        RouteStop previous = previousStop(stops, current);
        RouteStop nextOperational = nextOperationalAfter(stops, current.stopOrder());

        if (!current.operational()) {
            return new Plan(
                    SimulationOutcome.HALTED,
                    previous == null ? null : previous.stationId(),
                    previous == null ? null : previous.stationName(),
                    current.stationId(),
                    current.stationName(),
                    nextOperational == null ? null : nextOperational.stationId(),
                    nextOperational == null ? null : nextOperational.stationName(),
                    step,
                    total,
                    List.of(),
                    "Train is at " + current.stationName()
                            + " (" + current.status()
                            + "). Movement is halted until the station is operational.",
                    false,
                    false);
        }

        if (nextOperational == null) {
            return new Plan(
                    SimulationOutcome.ROUTE_COMPLETED,
                    previous == null ? null : previous.stationId(),
                    previous == null ? null : previous.stationName(),
                    current.stationId(),
                    current.stationName(),
                    null,
                    null,
                    step,
                    total,
                    List.of(),
                    "Route Completed Successfully",
                    false,
                    true);
        }

        List<String> skipped = skippedBetween(stops, current.stopOrder(),
                nextOperational.stopOrder());
        String message = "Train arrived at " + nextOperational.stationName();
        if (!skipped.isEmpty()) {
            message += ". Skipped closed or maintenance stops: "
                    + String.join(", ", skipped);
        }

        RouteStop afterNext = nextOperationalAfter(stops, nextOperational.stopOrder());
        boolean completed = afterNext == null;
        if (completed) {
            message = "Route Completed Successfully. Arrived at "
                    + nextOperational.stationName();
            if (!skipped.isEmpty()) {
                message += ". Skipped closed or maintenance stops: "
                        + String.join(", ", skipped);
            }
        }

        return new Plan(
                completed
                        ? SimulationOutcome.ROUTE_COMPLETED
                        : SimulationOutcome.MOVED,
                current.stationId(),
                current.stationName(),
                nextOperational.stationId(),
                nextOperational.stationName(),
                afterNext == null ? null : afterNext.stationId(),
                afterNext == null ? null : afterNext.stationName(),
                indexOf(stops, nextOperational.stationId()) + 1,
                total,
                skipped,
                message,
                true,
                completed);
    }

    private static Plan reject(String message) {
        return new Plan(
                SimulationOutcome.REJECTED,
                null, null, null, null, null, null,
                0, 0, List.of(), message, false, false);
    }

    private static RouteStop firstOperational(List<RouteStop> stops) {
        for (RouteStop stop : stops) {
            if (stop.operational()) {
                return stop;
            }
        }
        return null;
    }

    private static RouteStop nextOperationalAfter(List<RouteStop> stops, int stopOrder) {
        for (RouteStop stop : stops) {
            if (stop.stopOrder() > stopOrder && stop.operational()) {
                return stop;
            }
        }
        return null;
    }

    private static RouteStop previousStop(List<RouteStop> stops, RouteStop current) {
        RouteStop previous = null;
        for (RouteStop stop : stops) {
            if (stop.stationId() == current.stationId()) {
                return previous;
            }
            previous = stop;
        }
        return null;
    }

    private static RouteStop find(List<RouteStop> stops, int stationId) {
        for (RouteStop stop : stops) {
            if (stop.stationId() == stationId) {
                return stop;
            }
        }
        return null;
    }

    private static int indexOf(List<RouteStop> stops, int stationId) {
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).stationId() == stationId) {
                return i;
            }
        }
        return -1;
    }

    private static List<String> skippedBetween(
            List<RouteStop> stops,
            int fromOrder,
            int toOrder) {

        List<String> skipped = new ArrayList<>();
        for (RouteStop stop : stops) {
            if (stop.stopOrder() > fromOrder
                    && stop.stopOrder() < toOrder
                    && !stop.operational()) {
                skipped.add(stop.stationName());
            }
        }
        return skipped;
    }

    public static List<RouteStop> ordered(List<RouteStop> stops) {
        return Objects.requireNonNullElse(stops, List.<RouteStop>of()).stream()
                .sorted(Comparator.comparingInt(RouteStop::stopOrder))
                .toList();
    }
}
