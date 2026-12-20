package com.metromind.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SimulationPlannerTest {

    private final SimulationPlanner planner = new SimulationPlanner();

    private static RouteStop stop(
            int id, String name, int order, String status) {
        return new RouteStop(id, name, order, status, order);
    }

    private List<RouteStop> patnaSample() {
        return List.of(
                stop(1, "Patna Junction", 1, "OPERATIONAL"),
                stop(2, "Rajendra Nagar", 2, "OPERATIONAL"),
                stop(3, "Zero Mile", 3, "OPERATIONAL"),
                stop(4, "Danapur", 4, "OPERATIONAL"),
                stop(5, "Patliputra", 5, "OPERATIONAL"));
    }

    @Test
    void initializesAtTheFirstOperationalStation() {
        SimulationPlanner.Plan plan = planner.plan(patnaSample(), null);

        assertEquals(SimulationOutcome.INITIALIZED, plan.outcome());
        assertEquals(1, plan.currentStationId());
        assertEquals("Patna Junction", plan.currentStationName());
        assertEquals("Rajendra Nagar", plan.nextStationName());
        assertTrue(plan.writeMove());
        assertFalse(plan.writeStopped());
    }

    @Test
    void movesToTheNextStation() {
        SimulationPlanner.Plan plan = planner.plan(patnaSample(), 1);

        assertEquals(SimulationOutcome.MOVED, plan.outcome());
        assertEquals("Patna Junction", plan.previousStationName());
        assertEquals("Rajendra Nagar", plan.currentStationName());
        assertEquals("Zero Mile", plan.nextStationName());
        assertEquals(2, plan.currentStep());
        assertTrue(plan.writeMove());
    }

    @Test
    void arrivingAtTheLastStationCompletesTheRoute() {
        SimulationPlanner.Plan plan = planner.plan(patnaSample(), 4);

        assertEquals(SimulationOutcome.ROUTE_COMPLETED, plan.outcome());
        assertEquals("Patliputra", plan.currentStationName());
        assertNull(plan.nextStationName());
        assertTrue(plan.writeMove());
        assertTrue(plan.writeStopped());
        assertTrue(plan.message().contains("Route Completed Successfully"));
    }

    @Test
    void repeatedMovementAtTheFinalStationDoesNotWrite() {
        SimulationPlanner.Plan first = planner.plan(patnaSample(), 4);
        SimulationPlanner.Plan again = planner.plan(patnaSample(), 5);

        assertEquals(SimulationOutcome.ROUTE_COMPLETED, first.outcome());
        assertEquals(SimulationOutcome.ROUTE_COMPLETED, again.outcome());
        assertFalse(again.writeMove());
        assertTrue(again.writeStopped());
    }

    @Test
    void rejectsAStationThatIsNotOnTheRoute() {
        SimulationPlanner.Plan plan = planner.plan(patnaSample(), 99);

        assertEquals(SimulationOutcome.REJECTED, plan.outcome());
        assertFalse(plan.writeMove());
        assertTrue(plan.message().contains("not on this route"));
    }

    @Test
    void rejectsAnEmptyRoute() {
        SimulationPlanner.Plan plan = planner.plan(List.of(), null);

        assertEquals(SimulationOutcome.REJECTED, plan.outcome());
    }

    @Test
    void bypassesAClosedStationAhead() {
        List<RouteStop> stops = List.of(
                stop(1, "Patna Junction", 1, "OPERATIONAL"),
                stop(2, "Rajendra Nagar", 2, "CLOSED"),
                stop(3, "Zero Mile", 3, "OPERATIONAL"),
                stop(4, "Danapur", 4, "OPERATIONAL"));

        SimulationPlanner.Plan plan = planner.plan(stops, 1);

        assertEquals(SimulationOutcome.MOVED, plan.outcome());
        assertEquals("Zero Mile", plan.currentStationName());
        assertEquals("Danapur", plan.nextStationName());
        assertTrue(plan.skippedStations().contains("Rajendra Nagar"));
    }

    @Test
    void haltsWhenTheTrainIsSittingOnAMaintenanceStation() {
        List<RouteStop> stops = List.of(
                stop(1, "Patna Junction", 1, "OPERATIONAL"),
                stop(2, "Rajendra Nagar", 2, "MAINTENANCE"),
                stop(3, "Zero Mile", 3, "OPERATIONAL"));

        SimulationPlanner.Plan plan = planner.plan(stops, 2);

        assertEquals(SimulationOutcome.HALTED, plan.outcome());
        assertFalse(plan.writeMove());
        assertEquals("Rajendra Nagar", plan.currentStationName());
    }

    @Test
    void inactiveLookingRouteWithNoOperationalStopsIsRejected() {
        List<RouteStop> stops = List.of(
                stop(1, "Closed A", 1, "CLOSED"),
                stop(2, "Closed B", 2, "MAINTENANCE"));

        SimulationPlanner.Plan plan = planner.plan(stops, null);

        assertEquals(SimulationOutcome.REJECTED, plan.outcome());
    }
}
