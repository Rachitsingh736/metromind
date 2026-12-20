package com.metromind.simulation;

import java.time.LocalDateTime;
import java.util.List;

public record SimulationStepResult(
        int trainId,
        String trainNumber,
        int routeId,
        String routeName,
        String previousStation,
        String currentStation,
        String nextStation,
        String trainStatus,
        SimulationOutcome outcome,
        SimulationRunState runState,
        String message,
        LocalDateTime timestamp,
        int currentStep,
        int totalStops,
        List<String> skippedStations,
        boolean busy) {

    public static SimulationStepResult busy(int trainId, int routeId) {
        return new SimulationStepResult(
                trainId,
                null,
                routeId,
                null,
                null,
                null,
                null,
                null,
                SimulationOutcome.BUSY,
                SimulationRunState.RUNNING,
                "A movement for this train is already in progress.",
                LocalDateTime.now(),
                0,
                0,
                List.of(),
                true);
    }

    public boolean routeCompleted() {
        return outcome == SimulationOutcome.ROUTE_COMPLETED;
    }

    public boolean rejected() {
        return outcome == SimulationOutcome.REJECTED;
    }
}
