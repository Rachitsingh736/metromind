package com.metromind.simulation;

public record RouteStop(
        int stationId,
        String stationName,
        int stopOrder,
        String status,
        double distanceFromStart) {

    public boolean operational() {
        return "OPERATIONAL".equalsIgnoreCase(status);
    }
}
