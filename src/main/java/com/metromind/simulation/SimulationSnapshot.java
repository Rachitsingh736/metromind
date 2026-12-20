package com.metromind.simulation;

import java.util.List;

public record SimulationSnapshot(
        int trainId,
        String trainNumber,
        String trainName,
        String trainStatus,
        int routeId,
        String routeName,
        boolean routeActive,
        Integer currentStationId,
        String currentStationName,
        String previousStationName,
        String nextStationName,
        int currentStep,
        int totalStops,
        List<RouteStop> stops) {
}
