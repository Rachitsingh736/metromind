package com.metromind.simulation;

/**
 * Desktop simulator session. Pause stops scheduling; it does not cancel
 * a database transaction that has already started.
 */
public final class SimulationSession {

    private SimulationRunState state = SimulationRunState.IDLE;
    private Integer trainId;
    private Integer routeId;
    private boolean stepInFlight;

    public SimulationRunState state() {
        return state;
    }

    public Integer trainId() {
        return trainId;
    }

    public Integer routeId() {
        return routeId;
    }

    public boolean stepInFlight() {
        return stepInFlight;
    }

    public void start(int trainId, int routeId) {
        if (trainId <= 0 || routeId <= 0) {
            throw new IllegalArgumentException("Select a train and a route.");
        }
        if (state == SimulationRunState.RUNNING && this.trainId != null
                && this.trainId == trainId) {
            throw new IllegalStateException(
                    "A simulation is already running for this train.");
        }
        this.trainId = trainId;
        this.routeId = routeId;
        this.state = SimulationRunState.RUNNING;
    }

    public void pause() {
        if (state == SimulationRunState.RUNNING) {
            state = SimulationRunState.PAUSED;
        }
    }

    public void resume() {
        if (state == SimulationRunState.PAUSED) {
            state = SimulationRunState.RUNNING;
        }
    }

    public void stop() {
        if (state != SimulationRunState.COMPLETED) {
            state = SimulationRunState.STOPPED;
        }
        stepInFlight = false;
    }

    public void complete() {
        state = SimulationRunState.COMPLETED;
        stepInFlight = false;
    }

    public void markStepStarted() {
        if (stepInFlight) {
            throw new IllegalStateException(
                    "A movement for this train is already in progress.");
        }
        stepInFlight = true;
    }

    public boolean tryMarkStepStarted() {
        if (stepInFlight) {
            return false;
        }
        stepInFlight = true;
        return true;
    }

    public void markStepFinished() {
        stepInFlight = false;
    }

    public boolean automaticTicksEnabled() {
        return state == SimulationRunState.RUNNING && !stepInFlight;
    }

    public boolean manualStepAllowed() {
        return trainId != null
                && routeId != null
                && state != SimulationRunState.COMPLETED
                && !stepInFlight;
    }

    public boolean selectionLocked() {
        return state == SimulationRunState.RUNNING
                || state == SimulationRunState.PAUSED;
    }

    public void resetSession() {
        state = SimulationRunState.IDLE;
        trainId = null;
        routeId = null;
        stepInFlight = false;
    }
}
