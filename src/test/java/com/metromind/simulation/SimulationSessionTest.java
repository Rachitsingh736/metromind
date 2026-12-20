package com.metromind.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimulationSessionTest {

    @Test
    void pauseStopsSchedulingAndResumeContinuesTheSameTrain() {
        SimulationSession session = new SimulationSession();
        session.start(1, 4);

        assertEquals(SimulationRunState.RUNNING, session.state());
        assertTrue(session.automaticTicksEnabled());

        session.pause();
        assertEquals(SimulationRunState.PAUSED, session.state());
        assertFalse(session.automaticTicksEnabled());
        assertTrue(session.manualStepAllowed());
        assertEquals(1, session.trainId());
        assertEquals(4, session.routeId());

        session.resume();
        assertEquals(SimulationRunState.RUNNING, session.state());
        assertTrue(session.automaticTicksEnabled());
    }

    @Test
    void overlappingStepsAreRejectedUntilFinished() {
        SimulationSession session = new SimulationSession();
        session.start(2, 1);
        assertTrue(session.tryMarkStepStarted());
        assertFalse(session.tryMarkStepStarted());
        assertFalse(session.automaticTicksEnabled());
        session.markStepFinished();
        assertTrue(session.tryMarkStepStarted());
    }

    @Test
    void stopDoesNotMarkACompletedRouteAndCompleteDisablesMovement() {
        SimulationSession session = new SimulationSession();
        session.start(3, 1);
        session.stop();
        assertEquals(SimulationRunState.STOPPED, session.state());

        session.start(3, 1);
        session.complete();
        session.stop();
        assertEquals(SimulationRunState.COMPLETED, session.state());
        assertFalse(session.manualStepAllowed());
    }

    @Test
    void cannotStartTheSameTrainTwiceWhileRunning() {
        SimulationSession session = new SimulationSession();
        session.start(8, 1);
        assertThrows(IllegalStateException.class, () -> session.start(8, 1));
    }

    @Test
    void resetClearsCapturedSelection() {
        SimulationSession session = new SimulationSession();
        session.start(1, 1);
        session.resetSession();
        assertEquals(SimulationRunState.IDLE, session.state());
        assertFalse(session.selectionLocked());
    }
}
