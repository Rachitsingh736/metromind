package com.metromind.simulation;

/**
 * Session state for the desktop simulator. This is not a trains.status value.
 * Database train status remains RUNNING, STOPPED, DELAYED, or CANCELLED.
 */
public enum SimulationRunState {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    STOPPED
}
