package com.metromind.controller;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.metromind.service.MetroSimulationService;
import com.metromind.simulation.DemoMode;
import com.metromind.simulation.RouteStop;
import com.metromind.simulation.SimulationOption;
import com.metromind.simulation.SimulationOutcome;
import com.metromind.simulation.SimulationRunState;
import com.metromind.simulation.SimulationSession;
import com.metromind.simulation.SimulationSnapshot;
import com.metromind.simulation.SimulationStepResult;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.FlowPane;
import javafx.util.Duration;

public class SimulationController {

    private static final DateTimeFormatter CLOCK =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML private ComboBox<SimulationOption> trainCombo;
    @FXML private ComboBox<SimulationOption> routeCombo;
    @FXML private ComboBox<String> speedCombo;
    @FXML private Button startButton;
    @FXML private Button pauseButton;
    @FXML private Button resumeButton;
    @FXML private Button stopButton;
    @FXML private Button nextButton;
    @FXML private Button resetButton;
    @FXML private Label trainNumberValue;
    @FXML private Label routeNameValue;
    @FXML private Label previousStationValue;
    @FXML private Label currentStationValue;
    @FXML private Label nextStationValue;
    @FXML private Label trainStatusValue;
    @FXML private Label simStateValue;
    @FXML private Label progressValue;
    @FXML private Label stepValue;
    @FXML private Label clockValue;
    @FXML private Label messageLabel;
    @FXML private Label completionBanner;
    @FXML private FlowPane progressBox;
    @FXML private ListView<String> eventLog;

    private final MetroSimulationService simulationService = new MetroSimulationService();
    private final SimulationSession session = new SimulationSession();
    private final Timeline timeline = new Timeline();
    private ExecutorService dbExecutor;
    private volatile Task<SimulationStepResult> activeTask;

    @FXML
    private void initialize() {
        dbExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "metromind-simulation");
            thread.setDaemon(true);
            return thread;
        });

        speedCombo.getItems().setAll(
                "Slow (5 s simulated interval)",
                "Normal (3 s simulated interval)",
                "Fast (1 s simulated interval)"
        );
        speedCombo.setValue("Normal (3 s simulated interval)");
        speedCombo.setOnAction(event -> rebuildTimeline());

        timeline.setCycleCount(Timeline.INDEFINITE);
        rebuildTimeline();

        boolean demo = DemoMode.enabled();
        resetButton.setVisible(demo);
        resetButton.setManaged(demo);

        loadCatalog();
        refreshButtons();
        log("Operations desk ready. Academic simulation only.");
    }

    public void pauseForNavigation() {
        if (session.state() == SimulationRunState.RUNNING) {
            handlePause();
            log("Paused because the simulation page is no longer visible.");
        }
    }

    public void shutdown() {
        timeline.stop();
        session.stop();
        Task<SimulationStepResult> task = activeTask;
        if (task != null) {
            task.cancel(false);
        }
        if (dbExecutor != null) {
            dbExecutor.shutdown();
            try {
                dbExecutor.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            dbExecutor.shutdownNow();
        }
    }

    @FXML
    private void handleStart() {
        SimulationOption train = trainCombo.getValue();
        SimulationOption route = routeCombo.getValue();
        if (train == null || route == null) {
            messageLabel.setText("Select a train and a route.");
            return;
        }
        try {
            String blocked = simulationService.describeIncompatibility(train.id(), route.id());
            if (blocked != null) {
                messageLabel.setText(blocked);
                return;
            }
            session.start(train.id(), route.id());
        } catch (SQLException | IllegalArgumentException | IllegalStateException error) {
            messageLabel.setText(error.getMessage() == null
                    ? "Unable to start this simulation."
                    : error.getMessage());
            return;
        }
        completionBanner.setText("");
        rebuildTimeline();
        timeline.playFromStart();
        log("Automatic movement started for " + train + " on " + route + ".");
        refreshButtons();
        runStep();
    }

    @FXML
    private void handlePause() {
        session.pause();
        timeline.pause();
        messageLabel.setText("Simulation paused. An in-flight movement will finish.");
        log("Paused.");
        refreshButtons();
    }

    @FXML
    private void handleResume() {
        if (session.state() != SimulationRunState.PAUSED) {
            return;
        }
        session.resume();
        timeline.play();
        messageLabel.setText("Simulation resumed.");
        log("Resumed.");
        refreshButtons();
    }

    @FXML
    private void handleStop() {
        timeline.stop();
        session.stop();
        messageLabel.setText("Simulation stopped. The train was not marked cancelled.");
        log("Stopped scheduling. Train status is unchanged by Stop.");
        refreshButtons();
    }

    @FXML
    private void handleNextStation() {
        if (!session.manualStepAllowed()) {
            if (session.trainId() == null) {
                SimulationOption train = trainCombo.getValue();
                SimulationOption route = routeCombo.getValue();
                if (train == null || route == null) {
                    messageLabel.setText("Select a train and a route.");
                    return;
                }
                session.start(train.id(), route.id());
                session.pause();
            } else {
                messageLabel.setText("Manual movement is not available right now.");
                refreshButtons();
                return;
            }
        }
        runStep();
    }

    @FXML
    private void handleResetDemo() {
        if (!DemoMode.enabled()) {
            messageLabel.setText("Reset Demo is disabled outside demo mode.");
            return;
        }
        SimulationOption train = trainCombo.getValue();
        if (train == null) {
            messageLabel.setText("Select a demo train to reset.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reset Demo");
        confirm.setHeaderText("Reset this train in the demo database?");
        confirm.setContentText(
                "This clears the current station of "
                        + train
                        + " in the connected database. "
                        + "Use only on metromind_dev. Never use this on historical records.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        timeline.stop();
        session.resetSession();
        dbExecutor.execute(() -> {
            try {
                simulationService.resetDemoTrain(train.id());
                Platform.runLater(() -> {
                    log("Demo train reset.");
                    messageLabel.setText("Demo train location cleared.");
                    completionBanner.setText("");
                    refreshSnapshot();
                    refreshButtons();
                });
            } catch (Exception error) {
                Platform.runLater(() ->
                        messageLabel.setText(safeMessage(error)));
            }
        });
    }

    private void runStep() {
        Integer trainId = session.trainId();
        Integer routeId = session.routeId();
        if (trainId == null || routeId == null) {
            return;
        }
        if (!session.tryMarkStepStarted()) {
            return;
        }
        refreshButtons();

        Task<SimulationStepResult> task = new Task<>() {
            @Override
            protected SimulationStepResult call() throws Exception {
                return simulationService.moveTrainToNextStation(trainId, routeId);
            }
        };
        activeTask = task;
        task.setOnSucceeded(event -> {
            session.markStepFinished();
            activeTask = null;
            applyResult(task.getValue());
        });
        task.setOnFailed(event -> {
            session.markStepFinished();
            activeTask = null;
            Throwable error = task.getException();
            messageLabel.setText(safeMessage(error));
            log("Movement failed: " + safeMessage(error));
            refreshButtons();
        });
        task.setOnCancelled(event -> {
            session.markStepFinished();
            activeTask = null;
            refreshButtons();
        });
        dbExecutor.execute(task);
    }

    private void applyResult(SimulationStepResult result) {
        if (result == null) {
            return;
        }
        if (result.busy()) {
            log(result.message());
            refreshButtons();
            return;
        }
        if (result.rejected()) {
            timeline.pause();
            session.pause();
            messageLabel.setText(result.message());
            log(result.message());
            refreshButtons();
            return;
        }

        trainNumberValue.setText(blankToDash(result.trainNumber()));
        routeNameValue.setText(blankToDash(result.routeName()));
        previousStationValue.setText(blankToDash(result.previousStation()));
        currentStationValue.setText(blankToDash(result.currentStation()));
        nextStationValue.setText(blankToDash(result.nextStation()));
        trainStatusValue.setText(blankToDash(result.trainStatus()));
        simStateValue.setText(result.runState().name());
        progressValue.setText(result.currentStep() + " / " + result.totalStops());
        stepValue.setText(String.valueOf(result.currentStep()));
        clockValue.setText(result.timestamp() == null
                ? "—"
                : result.timestamp().format(CLOCK));
        messageLabel.setText(result.message());
        log(result.message());

        if (result.routeCompleted()) {
            session.complete();
            timeline.stop();
            completionBanner.setText("Route Completed Successfully");
            log("Automatic movement stopped. Route complete.");
        } else if (result.outcome() == SimulationOutcome.HALTED) {
            session.pause();
            timeline.pause();
        }

        refreshSnapshot();
        refreshButtons();
    }

    private void refreshSnapshot() {
        Integer trainId = session.trainId() != null
                ? session.trainId()
                : idOf(trainCombo.getValue());
        Integer routeId = session.routeId() != null
                ? session.routeId()
                : idOf(routeCombo.getValue());
        if (trainId == null || routeId == null) {
            return;
        }
        dbExecutor.execute(() -> {
            try {
                SimulationSnapshot snapshot =
                        simulationService.loadSnapshot(trainId, routeId);
                Platform.runLater(() -> renderProgress(snapshot));
            } catch (SQLException ignored) {
                // Snapshot refresh is best-effort after a successful step.
            }
        });
    }

    private void renderProgress(SimulationSnapshot snapshot) {
        progressBox.getChildren().clear();
        List<RouteStop> stops = snapshot.stops();
        Integer currentId = snapshot.currentStationId();
        boolean seenCurrent = currentId == null;
        for (RouteStop stop : stops) {
            Label chip = new Label(stop.stationName());
            chip.getStyleClass().add("stop-chip");
            if (!stop.operational()) {
                chip.getStyleClass().add("stop-closed");
            } else if (currentId != null && stop.stationId() == currentId) {
                chip.getStyleClass().add("stop-current");
                seenCurrent = true;
            } else if (!seenCurrent) {
                chip.getStyleClass().add("stop-done");
            } else {
                chip.getStyleClass().add("stop-next");
            }
            progressBox.getChildren().add(chip);
        }
        if (snapshot.currentStationName() != null) {
            currentStationValue.setText(snapshot.currentStationName());
        }
        if (snapshot.previousStationName() != null) {
            previousStationValue.setText(snapshot.previousStationName());
        }
        nextStationValue.setText(blankToDash(snapshot.nextStationName()));
        trainStatusValue.setText(blankToDash(snapshot.trainStatus()));
        progressValue.setText(snapshot.currentStep() + " / " + snapshot.totalStops());
    }

    private void loadCatalog() {
        dbExecutor.execute(() -> {
            try {
                List<SimulationOption> trains = simulationService.listTrains();
                List<SimulationOption> routes = simulationService.listActiveRoutes();
                Platform.runLater(() -> {
                    trainCombo.getItems().setAll(trains);
                    routeCombo.getItems().setAll(routes);
                    if (trains.isEmpty()) {
                        messageLabel.setText("No trains found in the connected database.");
                    } else if (routes.isEmpty()) {
                        messageLabel.setText("No active routes found in the connected database.");
                    }
                });
            } catch (Exception error) {
                Platform.runLater(() ->
                        messageLabel.setText(safeMessage(error)));
            }
        });
    }

    private void rebuildTimeline() {
        boolean playing = timeline.getStatus() == Timeline.Status.RUNNING;
        timeline.stop();
        timeline.getKeyFrames().setAll(
                new KeyFrame(Duration.seconds(selectedIntervalSeconds()), event -> {
                    if (session.automaticTicksEnabled()) {
                        runStep();
                    }
                })
        );
        if (playing && session.state() == SimulationRunState.RUNNING) {
            timeline.play();
        }
    }

    private double selectedIntervalSeconds() {
        String value = speedCombo.getValue();
        if (value != null && value.startsWith("Slow")) {
            return 5;
        }
        if (value != null && value.startsWith("Fast")) {
            return 1;
        }
        return 3;
    }

    private void refreshButtons() {
        boolean completed = session.state() == SimulationRunState.COMPLETED;
        boolean running = session.state() == SimulationRunState.RUNNING;
        boolean paused = session.state() == SimulationRunState.PAUSED;
        boolean busy = session.stepInFlight();
        startButton.setDisable(running || completed || busy);
        pauseButton.setDisable(!running);
        resumeButton.setDisable(!paused);
        stopButton.setDisable(session.state() == SimulationRunState.IDLE);
        nextButton.setDisable(completed || busy);
        trainCombo.setDisable(session.selectionLocked());
        routeCombo.setDisable(session.selectionLocked());
        simStateValue.setText(session.state().name());
    }

    private void log(String line) {
        String stamp = java.time.LocalTime.now().format(CLOCK);
        eventLog.getItems().add(0, stamp + "  " + line);
        if (eventLog.getItems().size() > 200) {
            eventLog.getItems().remove(200, eventLog.getItems().size());
        }
    }

    private static Integer idOf(SimulationOption option) {
        return option == null ? null : option.id();
    }

    private static String blankToDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private static String safeMessage(Throwable error) {
        if (error == null || error.getMessage() == null) {
            return "Unable to run the simulation step.";
        }
        String message = error.getMessage();
        if (message.toLowerCase().contains("password")
                || message.contains("@")) {
            return "Could not complete the simulation step.";
        }
        return message;
    }
}
