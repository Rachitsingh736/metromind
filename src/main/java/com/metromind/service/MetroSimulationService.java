package com.metromind.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import com.metromind.dao.SimulationDAO;
import com.metromind.simulation.DemoMode;
import com.metromind.simulation.SimulationOption;
import com.metromind.simulation.SimulationOutcome;
import com.metromind.simulation.SimulationPlanner;
import com.metromind.simulation.SimulationPlanner.Plan;
import com.metromind.simulation.SimulationRunState;
import com.metromind.simulation.SimulationSnapshot;
import com.metromind.simulation.SimulationStepResult;
import com.metromind.simulation.TrainMovementGuard;
import com.metromind.util.DBConnection;

public class MetroSimulationService {

    private final SimulationDAO simulationDAO;
    private final SimulationPlanner planner;
    private final TrainMovementGuard movementGuard;

    public MetroSimulationService() {
        this(new SimulationDAO(), new SimulationPlanner(), new TrainMovementGuard());
    }

    public MetroSimulationService(
            SimulationDAO simulationDAO,
            SimulationPlanner planner,
            TrainMovementGuard movementGuard) {
        this.simulationDAO = simulationDAO;
        this.planner = planner;
        this.movementGuard = movementGuard;
    }

    public List<SimulationOption> listTrains() throws SQLException {
        return simulationDAO.listTrains();
    }

    public List<SimulationOption> listActiveRoutes() throws SQLException {
        return simulationDAO.listActiveRoutes();
    }

    public SimulationSnapshot loadSnapshot(int trainId, int routeId)
            throws SQLException {
        return simulationDAO.loadSnapshot(trainId, routeId);
    }

    public String describeIncompatibility(int trainId, int routeId) throws SQLException {
        SimulationSnapshot snapshot = simulationDAO.loadSnapshot(trainId, routeId);
        if (snapshot.routeName() != null && snapshot.routeName().startsWith("ITN-")) {
            return "This is a passenger itinerary, not an operational train route.";
        }
        if (!snapshot.routeActive()) {
            return "The selected route is inactive.";
        }
        if (snapshot.stops() == null || snapshot.stops().size() < 2) {
            return "The selected route does not have at least two stops.";
        }
        Plan preview = planner.plan(snapshot.stops(), snapshot.currentStationId());
        if (preview.outcome() == SimulationOutcome.REJECTED) {
            return preview.message()
                    + " Choose an operational corridor that includes the train's current station, or initialize the train at the first stop of this route.";
        }
        return null;
    }

    public SimulationStepResult moveTrainToNextStation(int trainId, int routeId)
            throws SQLException {

        if (trainId <= 0 || routeId <= 0) {
            throw new IllegalArgumentException(
                    "Train and route must be selected.");
        }

        if (!movementGuard.tryAcquire(trainId)) {
            return SimulationStepResult.busy(trainId, routeId);
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                SimulationSnapshot snapshot =
                        simulationDAO.loadSnapshot(con, trainId, routeId, true);

                if ("CANCELLED".equalsIgnoreCase(snapshot.trainStatus())) {
                    con.commit();
                    return rejected(snapshot, "Cancelled train cannot be simulated.");
                }
                if (!snapshot.routeActive()) {
                    con.commit();
                    return rejected(snapshot, "This route is inactive.");
                }

                Plan plan = planner.plan(
                        snapshot.stops(),
                        snapshot.currentStationId());

                if (plan.outcome() == SimulationOutcome.REJECTED
                        || plan.outcome() == SimulationOutcome.HALTED) {
                    con.commit();
                    return toResult(snapshot, plan, snapshot.trainStatus());
                }

                if (plan.writeMove()) {
                    String nextStatus = plan.writeStopped() ? "STOPPED" : "RUNNING";
                    simulationDAO.updateTrainLocation(
                            con,
                            trainId,
                            plan.currentStationId(),
                            nextStatus);
                    con.commit();
                    return toResult(snapshot, plan, nextStatus);
                }

                if (plan.outcome() == SimulationOutcome.ROUTE_COMPLETED
                        && plan.writeStopped()
                        && "RUNNING".equalsIgnoreCase(snapshot.trainStatus())
                        && snapshot.currentStationId() != null) {
                    simulationDAO.updateTrainLocation(
                            con,
                            trainId,
                            snapshot.currentStationId(),
                            "STOPPED");
                    con.commit();
                    return toResult(snapshot, plan, "STOPPED");
                }

                con.commit();
                String status = plan.outcome() == SimulationOutcome.ROUTE_COMPLETED
                        && "RUNNING".equalsIgnoreCase(snapshot.trainStatus())
                        ? "STOPPED"
                        : snapshot.trainStatus();
                return toResult(snapshot, plan, status);

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } finally {
            movementGuard.release(trainId);
        }
    }

    public boolean resetDemoTrain(int trainId) throws SQLException {
        if (!DemoMode.enabled()) {
            throw new IllegalStateException(
                    "Reset Demo is available only when METROMIND_DEMO_MODE=true.");
        }
        if (trainId <= 0) {
            throw new IllegalArgumentException("Select a train first.");
        }
        if (!movementGuard.tryAcquire(trainId)) {
            throw new SQLException(
                    "Cannot reset while this train is moving.");
        }
        try {
            return simulationDAO.resetDemoTrain(trainId);
        } finally {
            movementGuard.release(trainId);
        }
    }

    public TrainMovementGuard movementGuard() {
        return movementGuard;
    }

    private SimulationStepResult rejected(
            SimulationSnapshot snapshot,
            String message) {

        return new SimulationStepResult(
                snapshot.trainId(),
                snapshot.trainNumber(),
                snapshot.routeId(),
                snapshot.routeName(),
                snapshot.previousStationName(),
                snapshot.currentStationName(),
                snapshot.nextStationName(),
                snapshot.trainStatus(),
                SimulationOutcome.REJECTED,
                SimulationRunState.PAUSED,
                message,
                LocalDateTime.now(),
                snapshot.currentStep(),
                snapshot.totalStops(),
                List.of(),
                false);
    }

    private SimulationStepResult toResult(
            SimulationSnapshot snapshot,
            Plan plan,
            String trainStatus) {

        SimulationRunState runState = switch (plan.outcome()) {
            case ROUTE_COMPLETED -> SimulationRunState.COMPLETED;
            case HALTED, REJECTED -> SimulationRunState.PAUSED;
            case BUSY -> SimulationRunState.RUNNING;
            default -> SimulationRunState.RUNNING;
        };

        return new SimulationStepResult(
                snapshot.trainId(),
                snapshot.trainNumber(),
                snapshot.routeId(),
                snapshot.routeName(),
                plan.previousStationName(),
                plan.currentStationName(),
                plan.nextStationName(),
                trainStatus,
                plan.outcome(),
                runState,
                plan.message(),
                LocalDateTime.now(),
                plan.currentStep(),
                plan.totalStops(),
                plan.skippedStations(),
                false);
    }
}
