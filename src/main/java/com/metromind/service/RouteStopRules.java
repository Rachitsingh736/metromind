package com.metromind.service;

/**
 * Checks a stop before it is inserted into route_stations.
 * Null neighbour distances mean that side of the route has no stop yet.
 */
public final class RouteStopRules {

    private RouteStopRules() {
    }

    public static void validate(
            int stopOrder,
            double distance,
            Double previousDistance,
            Double nextDistance) {

        if (stopOrder <= 0) {
            throw new IllegalArgumentException("Stop order must be positive.");
        }
        if (!Double.isFinite(distance) || distance < 0 || distance > 999999.99) {
            throw new IllegalArgumentException(
                    "Distance must be between 0 and 999999.99.");
        }
        if (previousDistance != null && distance < previousDistance) {
            throw new IllegalArgumentException(
                    "Distance cannot be less than the previous stop on this route.");
        }
        if (nextDistance != null && distance > nextDistance) {
            throw new IllegalArgumentException(
                    "Distance cannot be greater than the next stop on this route.");
        }
    }
}
