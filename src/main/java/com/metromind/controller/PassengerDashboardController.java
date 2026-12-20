package com.metromind.controller;

import com.metromind.dao.JourneyDAO;
import com.metromind.dao.JourneyDAO.Station;
import com.metromind.dao.PassengerDAO;
import com.metromind.model.Journey;
import com.metromind.model.User;
import com.metromind.service.PassengerSession;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import com.metromind.dao.TicketDAO;
import com.metromind.model.Ticket;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.math.BigDecimal;
import javafx.collections.FXCollections;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Priority;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import com.metromind.service.FareService;
import com.metromind.service.BookingPolicy;
import com.metromind.service.RefundRules;
import com.metromind.service.TicketValidityService;
import javafx.concurrent.Task;

import com.metromind.dao.MetroCardDAO;
import com.metromind.model.MetroCard;
import javafx.scene.control.TextInputDialog;
import java.util.Optional;
import com.metromind.dao.MetroCardDAO;
import com.metromind.model.MetroCard;
import com.metromind.dao.UserDAO;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.control.ScrollPane;
import com.metromind.MetroMindApp;
import com.metromind.util.DisplayIds;
import com.metromind.util.AdminDisplay;
import com.metromind.util.EmptyStates;
import com.metromind.util.DateFormats;
import com.metromind.service.RechargeRules;
import com.metromind.model.CardTransaction;
import com.metromind.dao.OperationsDAO;
import com.metromind.dao.SimulationDAO;
import com.metromind.dao.MetroNetworkDAO;
import com.metromind.service.JourneyPlanningService;
import com.metromind.ui.StationSearch;
import com.metromind.ui.MetroMapView;
import com.metromind.ui.LineSelectors;
import com.metromind.ui.JourneyGuideView;
import com.metromind.ui.JourneyResultCards;
import com.metromind.network.TravelItinerary;
import com.metromind.network.NetworkGraph;
import java.util.HashMap;
import java.util.Map;

import java.net.URL;


public class PassengerDashboardController {

    @FXML private BorderPane passengerRoot;
    @FXML private Label welcomeLabel;
    @FXML private Label sessionUserLabel;
    @FXML private Label sessionMetaLabel;
    @FXML private Label overviewStatusLabel;
    @FXML private Label kpiBalance;
    @FXML private Label kpiCardStatus;
    @FXML private Label kpiPlanned;
    @FXML private Label kpiBooked;
    @FXML private ScrollPane overviewPane;
    @FXML private StackPane contentHost;
    @FXML private ScrollPane moduleHost;
    @FXML private Button navDashboard;
    @FXML private Button navPlan;
    @FXML private Button navJourneys;
    @FXML private Button navBook;
    @FXML private Button navTickets;
    @FXML private Button navCard;
    @FXML private Button navRecharge;
    @FXML private Button navHistory;
    @FXML private Button navProfile;
    @FXML private Button navValidate;
    @FXML private Button navTrainStatus;
    @FXML private Button navTimetable;
    @FXML private Button navExploreMap;

    private User user;
    private PassengerSession passengerSession;
    private Button activeNav;
    private final PassengerDAO passengerDAO = new PassengerDAO();

    @FXML
    private void initialize() {
        applyTheme();
        highlight(navDashboard);
    }

    public void setUser(User user) {
        if (user == null || !"PASSENGER".equalsIgnoreCase(user.getRole())) {
            this.user = null;
            this.passengerSession = null;
            if (welcomeLabel != null) {
                welcomeLabel.setText("Passenger sign-in required.");
            }
            return;
        }
        this.user = user;
        this.passengerSession = null;
        try {
            passengerSession = PassengerSession.resolve(
                    user.getUserId(),
                    user.getUsername(),
                    user.getRole(),
                    passengerDAO);
        } catch (SQLException ignored) {
            passengerSession = null;
        }
        refreshSessionLabels();
        refreshOverview();
    }

    private void refreshSessionLabels() {
        String name = displayName();
        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome back!");
        }
        if (sessionUserLabel != null) {
            sessionUserLabel.setText(name);
        }
        if (sessionMetaLabel != null && user != null) {
            String extra = DisplayIds.user(user.getUserId());
            if (passengerSession != null) {
                extra += " · " + DisplayIds.passenger(passengerSession.passengerId());
            }
            sessionMetaLabel.setText(extra + " · Passenger");
        }
    }

    private String displayName() {
        if (passengerSession != null && !passengerSession.displayName().isBlank()) {
            return passengerSession.displayName();
        }
        return user == null ? "Passenger" : user.getUsername().replace('_', ' ');
    }

    private int requirePassengerId() throws SQLException {
        if (user == null) {
            throw new SQLException("Please log in again.");
        }
        if (passengerSession == null || passengerSession.userId() != user.getUserId()) {
            passengerSession = PassengerSession.resolve(
                    user.getUserId(),
                    user.getUsername(),
                    user.getRole(),
                    passengerDAO);
        }
        return passengerSession.passengerId();
    }

    @FXML
    private void handleHome() {
        if (moduleHost != null) {
            moduleHost.setVisible(false);
            moduleHost.setManaged(false);
            moduleHost.setContent(null);
        }
        if (overviewPane != null) {
            overviewPane.setVisible(true);
            overviewPane.setManaged(true);
        }
        highlight(navDashboard);
        refreshOverview();
    }

    private void showWorkspace(javafx.scene.Node content, Button nav) {
        if (overviewPane != null) {
            overviewPane.setVisible(false);
            overviewPane.setManaged(false);
        }
        if (moduleHost != null) {
            if (content != null) {
                content.getStyleClass().add("workspace-page");
            }
            moduleHost.setContent(content);
            moduleHost.setVvalue(0);
            moduleHost.setVisible(true);
            moduleHost.setManaged(true);
        }
        highlight(nav);
    }

    private void highlight(Button nav) {
        if (activeNav != null) {
            activeNav.getStyleClass().remove("nav-active");
        }
        activeNav = nav;
        if (activeNav != null && !activeNav.getStyleClass().contains("nav-active")) {
            activeNav.getStyleClass().add("nav-active");
        }
    }

    private void applyTheme() {
        if (passengerRoot == null) {
            return;
        }
        URL css = MetroMindApp.class.getResource("/css/admin.css");
        if (css == null) {
            return;
        }
        String uri = css.toExternalForm();
        if (!passengerRoot.getStylesheets().contains(uri)) {
            passengerRoot.getStylesheets().add(uri);
        }
    }

    private void refreshOverview() {
        if (user == null) {
            return;
        }
        try {
            int passengerId = requirePassengerId();
            MetroCardDAO cardDAO = new MetroCardDAO();
            MetroCard card = cardDAO.getCardByPassenger(passengerId);
            if (kpiBalance != null) {
                kpiBalance.setText(card == null
                        ? "—"
                        : AdminDisplay.rupees(card.getBalance()));
            }
            if (kpiCardStatus != null) {
                kpiCardStatus.setText(card == null ? "No card issued" : card.getCardStatus());
            }
            List<Journey> planned = new JourneyDAO().getPlannedJourneysByPassenger(passengerId);
            if (kpiPlanned != null) {
                kpiPlanned.setText(String.valueOf(planned.size()));
            }
            List<Ticket> tickets = new TicketDAO().getTicketsByPassenger(passengerId);
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            long booked = tickets.stream()
                    .filter(t -> "BOOKED".equals(TicketValidityService.displayStatus(
                            t.getTicketStatus(), t.getBookedAt(), t.getExpiresAt(), now)))
                    .count();
            if (kpiBooked != null) {
                kpiBooked.setText(String.valueOf(booked));
            }
            if (overviewStatusLabel != null) {
                overviewStatusLabel.setText("Unbooked journeys counts saved journeys with no ticket. "
                        + "My Journeys lists every saved journey. "
                        + DisplayIds.passenger(passengerId)
                        + " (account " + DisplayIds.user(user.getUserId()) + ").");
            }
        } catch (SQLException error) {
            if (overviewStatusLabel != null) {
                overviewStatusLabel.setText("Overview unavailable. The figures above were not refreshed.");
            }
        }
    }

    // ==================== MY PROFILE ====================

    @FXML
    private void handleMyProfile() {

        if (user == null) {
            showMessage("My Profile", "User information is unavailable.");
            return;
        }

        try {
            PassengerDAO.PassengerProfile profile =
                    passengerDAO.getProfile(user.getUserId());

            if (profile == null) {
                showMessage("My Profile", "Passenger profile was not found.");
                return;
            }

            Label heading = new Label("My Profile");
            heading.getStyleClass().add("page-title");
            Label sub = new Label("Personal details for this passenger account. Role and identifiers cannot be changed here.");
            sub.setWrapText(true);
            sub.getStyleClass().add("page-sub");

            TextField nameField = new TextField(valueOrNA(profile.getFullName()));
            TextField emailField = new TextField(valueOrBlank(profile.getEmail()));
            TextField phoneField = new TextField(valueOrBlank(profile.getPhone()));
            Label usernameValue = new Label(user.getUsername());
            Label typeValue = new Label(valueOrNA(profile.getPassengerType()));
            Label accountValue = new Label(DisplayIds.user(profile.getUserId()));
            Label passengerValue = new Label(DisplayIds.passenger(profile.getPassengerId()));
            Label roleValue = new Label("PASSENGER");
            Label status = new Label();
            status.setWrapText(true);

            Button save = new Button("Save Changes");
            save.getStyleClass().add("primary-button");
            Button cancel = new Button("Cancel Changes");
            save.setOnAction(event -> {
                try {
                    if (user.getUserId() != profile.getUserId()) {
                        status.setText("This profile does not belong to the signed-in account.");
                        return;
                    }
                    String email = emailField.getText() == null ? "" : emailField.getText().trim();
                    if (!email.isEmpty() && !email.contains("@")) {
                        status.setText("Enter a valid email address.");
                        return;
                    }
                    passengerDAO.updateProfile(
                            user.getUserId(),
                            nameField.getText(),
                            email,
                            phoneField.getText());
                    if (passengerSession != null) {
                        passengerSession = new PassengerSession(
                                passengerSession.userId(),
                                passengerSession.passengerId(),
                                user.getUsername(),
                                nameField.getText(),
                                "PASSENGER");
                    }
                    refreshSessionLabels();
                    status.setText("Profile saved.");
                } catch (IllegalArgumentException | SQLException error) {
                    status.setText(error.getMessage() == null
                            ? "Unable to save profile."
                            : error.getMessage());
                }
            });
            cancel.setOnAction(event -> handleMyProfile());

            VBox form = new VBox(8,
                    heading, sub,
                    labeled("Full Name", nameField),
                    labeled("Username", usernameValue),
                    labeled("Email", emailField),
                    labeled("Phone", phoneField),
                    labeled("Passenger Type", typeValue),
                    labeled("Account ID", accountValue),
                    labeled("Passenger ID", passengerValue),
                    labeled("Role", roleValue),
                    new HBox(10, save, cancel),
                    status);
            form.setPadding(new Insets(20));
            showWorkspace(form, navProfile);

        } catch (SQLException e) {
            showMessage(
                    "Database Error",
                    "Unable to load your profile. Please try again."
            );
        }
    }

    private static VBox labeled(String caption, javafx.scene.Node field) {
        Label label = new Label(caption);
        label.getStyleClass().add("kpi-label");
        return new VBox(4, label, field);
    }

    private String valueOrBlank(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString();
    }

    private String valueOrNA(Object value) {
        if (value == null || value.toString().isBlank()) {
            return "Not provided";
        }

        return value.toString();
    }

    // ==================== PLAN JOURNEY ====================

    @FXML
    private void handlePlanJourney() {

        if (user == null) {
            showMessage("Plan Journey", "Please log in again.");
            return;
        }

        JourneyDAO journeyDAO = new JourneyDAO();
        JourneyPlanningService planner = new JourneyPlanningService();
        NetworkGraph graph;
        Map<Integer, List<String>> linesByStation = new HashMap<>();
        List<Station> stations;
        try {
            stations = journeyDAO.getAllStations();
            graph = new MetroNetworkDAO().loadGraph();
            for (Station station : stations) {
                linesByStation.put(station.getStationId(),
                        graph.lines(station.getStationId()).stream().map(graph::lineName).toList());
            }
        } catch (SQLException error) {
            showMessage("Plan Journey", "Unable to load stations.");
            return;
        }
        if (stations.isEmpty()) {
            Button refresh = new Button("Refresh");
            refresh.getStyleClass().add("ghost-button");
            refresh.setOnAction(event -> handlePlanJourney());
            showWorkspace(EmptyStates.panel(
                    "No operational stations",
                    "No routes are available because no operational stations have been configured.",
                    refresh), navPlan);
            return;
        }

        ComboBox<Station> sourceCombo = StationSearch.searchable(
                stations, linesByStation, "From — Search source station");
        ComboBox<Station> destinationCombo = StationSearch.searchable(
                stations, linesByStation, "To — Search destination station");
        ComboBox<String> preferenceCombo = new ComboBox<>();
        preferenceCombo.getItems().addAll(
                "Minimum Line Changes", "Fewest Stops", "Fastest Estimated");
        preferenceCombo.setValue("Minimum Line Changes");
        preferenceCombo.setMaxWidth(Double.MAX_VALUE);

        Label statusLabel = new Label("Choose a departure and destination, then search routes.");
        statusLabel.setWrapText(true);
        Button searchButton = new Button("Search Routes");
        searchButton.getStyleClass().add("primary-button");
        searchButton.setDisable(true);
        Button swap = new Button("Swap");
        swap.getStyleClass().add("ghost-button");
        Button planButton = new Button("Plan This Journey");
        planButton.getStyleClass().add("primary-button");
        planButton.setDisable(true);
        final boolean[] saving = {false};
        MetroMapView mapView = new MetroMapView();
        mapView.setMinHeight(360);
        mapView.show(graph);
        JourneyGuideView guideView = new JourneyGuideView();
        JourneyResultCards resultCards = new JourneyResultCards();
        VBox afterSave = new VBox(10);
        Tab detailsTab = new Tab("Journey details");
        ScrollPane guideScroll = new ScrollPane(guideView);
        guideScroll.setFitToWidth(true);
        guideScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        detailsTab.setContent(guideScroll);
        Tab mapTab = new Tab("Route map");
        mapTab.setContent(mapView);
        TabPane journeyTabs = new TabPane(detailsTab, mapTab);
        journeyTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        journeyTabs.setMinHeight(380);
        VBox.setVgrow(journeyTabs, Priority.ALWAYS);

        Runnable clearResults = () -> {
            resultCards.showEmpty("Search for a station pair to see journeys.");
            planButton.setManaged(true);
            planButton.setVisible(true);
            planButton.setDisable(true);
            guideView.showPlaceholder("Choose a departure and destination, then search routes.");
            mapView.show(graph);
            afterSave.getChildren().clear();
        };

        Runnable revealMap = () -> {
            if (resultCards.selected() == null) {
                return;
            }
            journeyTabs.getSelectionModel().select(mapTab);
            mapView.focusJourney();
            if (moduleHost != null) {
                javafx.application.Platform.runLater(() -> moduleHost.setVvalue(1.0));
            }
        };

        Runnable saveSelected = () -> {
            if (saving[0]) {
                return;
            }
            Station source = sourceCombo.getValue();
            Station destination = destinationCombo.getValue();
            TravelItinerary selected = resultCards.selected();
            if (source == null || destination == null || selected == null) {
                statusLabel.setText("Select one journey option to continue.");
                return;
            }
            saving[0] = true;
            planButton.setDisable(true);
            try {
                int passengerId = requirePassengerId();
                int journeyId = planner.save(
                        passengerId,
                        selected,
                        source.getStationId(),
                        destination.getStationId());
                statusLabel.setText("Your journey has been saved successfully as "
                        + DisplayIds.journey(journeyId)
                        + ".");
                planButton.setVisible(false);
                planButton.setManaged(false);
                showPostPlanCheckout(afterSave, statusLabel, passengerId, journeyId, selected);
            } catch (SQLException | IllegalArgumentException error) {
                statusLabel.setText(error.getMessage() == null
                        ? "Unable to save your journey."
                        : error.getMessage());
                planButton.setDisable(false);
            } finally {
                saving[0] = false;
            }
        };

        resultCards.setHandlers(selected -> {
            boolean ok = selected != null;
            planButton.setDisable(!ok || saving[0]);
            if (!ok) {
                return;
            }
            guideView.show(selected, graph);
            mapView.show(graph, selected);
        }, () -> {
            journeyTabs.getSelectionModel().select(detailsTab);
            if (moduleHost != null) {
                javafx.application.Platform.runLater(() -> moduleHost.setVvalue(0.45));
            }
        }, revealMap);

        Runnable syncSearch = () -> searchButton.setDisable(
                sourceCombo.getValue() == null || destinationCombo.getValue() == null);
        swap.setOnAction(event -> {
            Station from = sourceCombo.getValue();
            Station to = destinationCombo.getValue();
            sourceCombo.setValue(to);
            destinationCombo.setValue(from);
            syncSearch.run();
            clearResults.run();
            statusLabel.setText("Stations swapped. Search again.");
        });

        sourceCombo.valueProperty().addListener((obs, old, value) -> {
            syncSearch.run();
            if (old != value) {
                clearResults.run();
            }
        });
        destinationCombo.valueProperty().addListener((obs, old, value) -> {
            syncSearch.run();
            if (old != value) {
                clearResults.run();
            }
        });
        preferenceCombo.valueProperty().addListener((obs, old, value) -> {
            if (old != value) {
                clearResults.run();
                statusLabel.setText("Preference changed. Search again for an updated recommendation.");
            }
        });

        searchButton.setOnAction(event -> {
            Station source = sourceCombo.getValue();
            Station destination = destinationCombo.getValue();
            clearResults.run();
            if (source == null || destination == null) {
                statusLabel.setText("Choose a departure and destination from the suggestions.");
                return;
            }
            if (source.getStationId() == destination.getStationId()) {
                statusLabel.setText("Source and destination must differ.");
                return;
            }
            searchButton.setDisable(true);
            statusLabel.setText("Searching distinct routes…");
            try {
                List<TravelItinerary> found = planner.search(
                        source.getStationId(),
                        destination.getStationId(),
                        preferenceCombo.getValue());
                resultCards.show(found);
                if (found.isEmpty()) {
                    statusLabel.setText("No connected journey is currently available between these stations.");
                } else if (found.size() == 1) {
                    statusLabel.setText("1 route found");
                } else {
                    statusLabel.setText(found.size() + " distinct routes found");
                }
            } catch (SQLException | IllegalArgumentException error) {
                statusLabel.setText("Unable to search routes. Please try again.");
            } finally {
                searchButton.setDisable(false);
            }
        });

        planButton.setOnAction(event -> saveSelected.run());

        Label titleLabel = new Label("Plan your metro journey");
        titleLabel.getStyleClass().add("page-title");
        Label hint = new Label("Search a station name. Internal IDs are not shown. Duration and fare are academic estimates, not live DMRC times.");
        hint.setWrapText(true);
        hint.getStyleClass().add("empty-body");
        Button reloadStations = new Button("Refresh stations");
        reloadStations.getStyleClass().add("ghost-button");
        reloadStations.setOnAction(event -> handlePlanJourney());
        HBox stationsRow = new HBox(10, sourceCombo, swap, destinationCombo);
        javafx.scene.layout.HBox.setHgrow(sourceCombo, Priority.ALWAYS);
        javafx.scene.layout.HBox.setHgrow(destinationCombo, Priority.ALWAYS);
        swap.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        searchButton.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        reloadStations.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        statusLabel.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        javafx.scene.layout.HBox.setHgrow(preferenceCombo, Priority.ALWAYS);
        HBox choices = new HBox(10, preferenceCombo, searchButton, reloadStations);
        HBox actions = new HBox(14, planButton, statusLabel);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        afterSave.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        VBox content = new VBox(12,
                titleLabel, hint, stationsRow, choices,
                resultCards, actions, afterSave, journeyTabs);
        content.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        content.setPadding(new Insets(8));
        showWorkspace(content, navPlan);
    }

    // ==================== OTHER DASHBOARD BUTTONS ====================


@FXML
private void handleBookTicket() {

    if (user == null) {
        showMessage("Book Ticket", "Please log in again.");
        return;
    }

    final int passengerId;

    try {
        passengerId = requirePassengerId();
    } catch (SQLException e) {
        e.printStackTrace();
        showMessage(
                "Database Error",
                e.getMessage() == null
                        ? "Passenger profile not found."
                        : e.getMessage()
        );
        return;
    }

    // Step 2: Initialize DAOs and services
    JourneyDAO journeyDAO = new JourneyDAO();
    TicketDAO ticketDAO = new TicketDAO();
    MetroCardDAO cardDAO = new MetroCardDAO();
    FareService fareService = new FareService();

    try {

        // Step 3: Get planned journeys
        List<Journey> plannedJourneys =
                journeyDAO.getPlannedJourneysByPassenger(passengerId);

        if (plannedJourneys == null || plannedJourneys.isEmpty()) {
            Button plan = new Button("Plan Journey");
            plan.getStyleClass().add("primary-button");
            plan.setOnAction(event -> handlePlanJourney());
            showWorkspace(EmptyStates.panel(
                    "You have not planned a journey yet.",
                    "Booking requires a saved planned journey that belongs to your passenger profile.",
                    plan), navBook);
            return;
        }

        // Step 4: Create journey selection ComboBox
        ComboBox<Journey> journeyCombo = new ComboBox<>();

        journeyCombo.getItems().addAll(plannedJourneys);
        journeyCombo.setPromptText("Select your planned journey");
        journeyCombo.setMaxWidth(Double.MAX_VALUE);

        journeyCombo.setCellFactory(listView ->
                new javafx.scene.control.ListCell<Journey>() {
                    @Override
                    protected void updateItem(Journey journey, boolean empty) {
                        super.updateItem(journey, empty);

                        if (empty || journey == null) {
                            setText(null);
                        } else {
                            setText(journeyChoiceLabel(journey));
                        }
                    }
                }
        );

        journeyCombo.setButtonCell(
                new javafx.scene.control.ListCell<Journey>() {
                    @Override
                    protected void updateItem(Journey journey, boolean empty) {
                        super.updateItem(journey, empty);

                        if (empty || journey == null) {
                            setText("Select your planned journey");
                        } else {
                            setText(journeyChoiceLabel(journey));
                        }
                    }
                }
        );

        // Step 5: Fare display
        Label fareLabel = new Label("Fare: Select a journey");

        fareLabel.setStyle(
                "-fx-font-size: 17px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #0f766e;"
        );

        // Step 6: Update fare when journey changes
        journeyCombo.setOnAction(event -> {

            Journey selectedJourney = journeyCombo.getValue();

            if (selectedJourney != null) {
                try {
                    java.math.BigDecimal fare =
                            fareService.calculateFare(
                                    selectedJourney.getDistance()
                            );

                    fareLabel.setText("Fare: ₹" + fare);

                } catch (IllegalArgumentException e) {
                    fareLabel.setText("Fare: Not available");
                    showMessage("Fare Error", e.getMessage());
                }
            }
        });

        // Step 7: Book Ticket button
        Button confirmButton = new Button("Confirm & Pay");

        confirmButton.setStyle(
                "-fx-background-color: #0f766e;"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 10 25;"
                + "-fx-background-radius: 6;"
                + "-fx-cursor: hand;"
        );

        confirmButton.setMaxWidth(Double.MAX_VALUE);

        Label checkout = new Label();
        checkout.setWrapText(true);
        VBox content = new VBox(18);

        confirmButton.setOnAction(event -> {

            Journey selectedJourney = journeyCombo.getValue();

            if (selectedJourney == null) {
                checkout.setText("Select a journey first.");
                return;
            }

            try {

                // Calculate fare
                java.math.BigDecimal fare =
                        fareService.calculateFare(
                                selectedJourney.getDistance()
                        );

                // Get passenger's Metro Card
                MetroCard card =
                        cardDAO.getCardByPassenger(passengerId);

                if (card == null) {
                    checkout.setText("You don't have a Metro Card. Issue one from My MetroCard.");
                    return;
                }

                if (!"ACTIVE".equalsIgnoreCase(card.getCardStatus())) {
                    checkout.setText("Your Metro Card is not active.");
                    return;
                }

                if (card.getBalance().compareTo(fare) < 0) {
                    checkout.setText("Insufficient balance. Fare ₹"
                            + fare
                            + " · available ₹"
                            + card.getBalance()
                            + ". Recharge your MetroCard.");
                    return;
                }

                if (!"CONFIRM".equals(confirmButton.getUserData())) {
                    checkout.setText(
                            "Confirm MetroCard deduction\nJourney: "
                            + selectedJourney.getSourceStation()
                            + " → "
                            + selectedJourney.getDestinationStation()
                            + "\nFare: ₹" + fare
                            + "\nBalance now: ₹" + card.getBalance()
                            + "\nBalance after payment: ₹"
                            + card.getBalance().subtract(fare)
                            + "\nPress Confirm & Pay again to commit. A retry after success returns the same ticket.");
                    confirmButton.setUserData("CONFIRM");
                    confirmButton.setText("Confirm deduction");
                    return;
                }

                Journey ownedJourney = Journey.selectOwned(
                        plannedJourneys,
                        selectedJourney.getJourneyId() == null
                                ? 0
                                : selectedJourney.getJourneyId(),
                        passengerId
                );

                confirmButton.setDisable(true);
                Ticket ticket = ticketDAO.bookTicketWithMetroCard(
                        passengerId,
                        ownedJourney.getJourneyId(),
                        card.getCardId(),
                        fare
                );

                if (ticket == null) {
                    checkout.setText("Unable to book your ticket.");
                    confirmButton.setDisable(false);
                    return;
                }

                MetroCard updatedCard =
                        cardDAO.getCardById(card.getCardId());

                checkout.setText(
                        "Ticket booked\nTicket Code: " + ticket.getTicketCode()
                        + "\nFare Paid: ₹" + fare
                        + "\nRemaining Balance: ₹"
                        + (updatedCard != null
                                ? updatedCard.getBalance()
                                : "Please refresh your card")
                        + "\nThis journey cannot be booked again."
                );
                Button viewTickets = new Button("My Tickets");
                viewTickets.getStyleClass().add("primary-button");
                viewTickets.setOnAction(click -> handleMyTickets());
                content.getChildren().add(viewTickets);

            } catch (SQLException | IllegalArgumentException e) {
                e.printStackTrace();
                checkout.setText(e.getMessage() != null
                        ? e.getMessage()
                        : "Unable to book ticket.");
                confirmButton.setDisable(false);
                confirmButton.setUserData(null);
                confirmButton.setText("Confirm & Pay");
            }
        });

        // Step 8: Create booking window
        Label titleLabel = new Label("Book Metro Ticket");

        titleLabel.setStyle(
                "-fx-font-size: 24px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #0f766e;"
        );

        Label instructionLabel =
                new Label("Select an eligible planned journey. Journeys that already have a ticket are not listed.");

        content.getChildren().setAll(
                titleLabel,
                instructionLabel,
                journeyCombo,
                fareLabel,
                confirmButton,
                checkout
        );

        content.setPadding(new Insets(25));
        showWorkspace(content, navBook);

    } catch (SQLException e) {
        e.printStackTrace();

        showMessage(
                "Database Error",
                "Unable to load planned journeys."
        );
    }
}



@FXML
private void handleMyTickets() {

    if (user == null) {
        showMessage("My Tickets", "Please log in again.");
        return;
    }

    final int passengerId;

    try {
        passengerId = requirePassengerId();
    } catch (SQLException e) {
        e.printStackTrace();
        showMessage(
                "Database Error",
                e.getMessage() == null
                        ? "Passenger profile not found."
                        : e.getMessage()
        );
        return;
    }

    // Step 2: Initialize Ticket DAO
    TicketDAO ticketDAO = new TicketDAO();

    try {

        // Step 3: Fetch passenger tickets
        List<Ticket> tickets =
                ticketDAO.getTicketsByPassenger(passengerId);

        // Step 4: Create ticket table
        TableView<Ticket> table = new TableView<>();

        TableColumn<Ticket, String> journeyColumn =
                new TableColumn<>("Journey");

        journeyColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        DisplayIds.journey(cell.getValue().getJourneyId())));

        TableColumn<Ticket, String> codeColumn =
                new TableColumn<>("Ticket Code");

        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("ticketCode")
        );

        TableColumn<Ticket, String> routeColumn =
                new TableColumn<>("Route");

        routeColumn.setCellValueFactory(
                new PropertyValueFactory<>("routeName")
        );

        TableColumn<Ticket, String> sourceColumn =
                new TableColumn<>("Source");

        sourceColumn.setCellValueFactory(
                new PropertyValueFactory<>("sourceStation")
        );

        TableColumn<Ticket, String> destinationColumn =
                new TableColumn<>("Destination");

        destinationColumn.setCellValueFactory(
                new PropertyValueFactory<>("destinationStation")
        );

        TableColumn<Ticket, java.math.BigDecimal> fareColumn =
                new TableColumn<>("Fare (₹)");

        fareColumn.setCellValueFactory(
                new PropertyValueFactory<>("fare")
        );

        TableColumn<Ticket, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("ticketStatus")
        );

        TableColumn<Ticket, String> dateColumn =
                new TableColumn<>("Booked At");

        dateColumn.setCellValueFactory(cellData -> {

            Ticket ticket = cellData.getValue();

            String date = DateFormats.dateTime(ticket.getBookedAt());

            return new javafx.beans.property.SimpleStringProperty(date);
        });

        table.getColumns().addAll(
                codeColumn,
                journeyColumn,
                sourceColumn,
                destinationColumn,
                fareColumn,
                statusColumn,
                dateColumn
        );
        table.setPlaceholder(EmptyStates.panel(
                "You have no tickets yet.",
                "Plan a journey, then book a ticket. " + BookingPolicy.CANCELLATION_NOTE,
                null));

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        // Step 5: Title and ticket count
        Label titleLabel = new Label("My Tickets");

        titleLabel.setStyle(
                "-fx-font-size: 24px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #0f766e;"
        );

        Label countLabel = new Label();

        countLabel.setStyle(
                "-fx-font-size: 14px;"
                + "-fx-text-fill: #475569;"
        );

        // Step 6: Cancel button
        Button planButton = new Button("Plan Journey");
        planButton.setOnAction(event -> handlePlanJourney());
        Button refreshButton = new Button("Refresh");
        Button detailsButton = new Button("View Details");
        detailsButton.setDisable(true);
        Button cancelButton = new Button("Cancel Ticket");
        cancelButton.setDisable(true);

        cancelButton.setStyle(
                "-fx-background-color: #dc2626;"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 10 20;"
                + "-fx-background-radius: 6;"
                + "-fx-cursor: hand;"
        );

        // Step 7: Refresh ticket list
        Runnable refreshTickets = () -> {

            try {

                List<Ticket> updatedTickets =
                        ticketDAO.getTicketsByPassenger(passengerId);

                table.setItems(
                        FXCollections.observableArrayList(
                                updatedTickets
                        )
                );

                java.time.LocalDateTime now = java.time.LocalDateTime.now();
                table.setMaxHeight(Math.min(420, 84 + Math.max(1, updatedTickets.size()) * 40));
                long booked = updatedTickets.stream().filter(t -> "BOOKED".equals(
                        TicketValidityService.displayStatus(
                                t.getTicketStatus(), t.getBookedAt(), t.getExpiresAt(), now))).count();
                long used = updatedTickets.stream().filter(t -> "USED".equalsIgnoreCase(t.getTicketStatus())).count();
                long cancelled = updatedTickets.stream().filter(t -> "CANCELLED".equalsIgnoreCase(t.getTicketStatus())).count();
                long expired = updatedTickets.stream().filter(t -> "EXPIRED".equals(
                        TicketValidityService.displayStatus(
                                t.getTicketStatus(), t.getBookedAt(), t.getExpiresAt(), now))).count();
                countLabel.setText(
                        "Total " + updatedTickets.size()
                        + "  ·  Booked " + booked
                        + "  ·  Used " + used
                        + "  ·  Cancelled " + cancelled
                        + "  ·  Expired " + expired
                );

            } catch (SQLException ex) {

                ex.printStackTrace();

                showMessage(
                        "Database Error",
                        "Unable to refresh tickets."
                );
            }
        };

        table.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldTicket, selected) -> {
                    detailsButton.setDisable(selected == null);
                    cancelButton.setDisable(
                            selected == null
                                    || !TicketValidityService.eligibleForEntry(
                                            selected.getTicketStatus(),
                                            selected.getBookedAt(),
                                            selected.getExpiresAt(),
                                            java.time.LocalDateTime.now()));
                });
        Label detailPanel = new Label("Select a ticket to inspect boarding, fare and status.");
        detailPanel.setWrapText(true);
        detailPanel.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        Label cancelNote = new Label();
        cancelNote.setWrapText(true);
        cancelNote.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        detailsButton.setOnAction(event -> {
            Ticket selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            String route = selected.getRouteName();
            String passengerRoute = route != null && route.startsWith("ITN-")
                    ? selected.getSourceStation() + " → " + selected.getDestinationStation()
                    : route;
            detailPanel.setText(
                    "MetroMind ticket " + selected.getTicketCode()
                    + "\nBoarding: " + selected.getSourceStation()
                    + "\nDestination: " + selected.getDestinationStation()
                    + "\nLine / corridor: " + passengerRoute
                    + "\nFare: " + AdminDisplay.rupees(selected.getFare())
                    + "\nPayment: MetroCard deduction (academic simulation)"
                    + "\nStatus: " + TicketValidityService.displayStatus(
                            selected.getTicketStatus(),
                            selected.getBookedAt(),
                            selected.getExpiresAt(),
                            java.time.LocalDateTime.now())
                    + "\nBooked: " + DateFormats.dateTime(selected.getBookedAt())
                    + "\nExpires: " + DateFormats.dateTime(selected.getExpiresAt())
                    + "\n"
                    + TicketValidityService.validityNote(
                            selected.getTicketStatus(),
                            selected.getBookedAt(),
                            selected.getExpiresAt(),
                            java.time.LocalDateTime.now()));
            if ("CANCELLED".equalsIgnoreCase(selected.getTicketStatus())) {
                try {
                    String refundText = ticketDAO.refundDetail(passengerId, selected.getTicketCode());
                    detailPanel.setText(detailPanel.getText()
                            + "\n"
                            + (refundText == null
                                    ? "Cancellation time was not stored. This ticket needs administrative review before any refund."
                                    : refundText));
                } catch (SQLException ex) {
                    detailPanel.setText(detailPanel.getText() + "\nRefund details could not be loaded.");
                }
            }
        });

        refreshButton.setOnAction(event -> refreshTickets.run());

        // Initial load
        refreshTickets.run();

        Label cancelTitle = new Label("Cancel Metro Ticket");
        cancelTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");
        Label cancelBody = new Label();
        cancelBody.setWrapText(true);
        cancelBody.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        Button confirmCancel = new Button("Confirm Cancellation");
        confirmCancel.setStyle(
                "-fx-background-color: #0f766e; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6;");
        Button keepTicket = new Button("Keep Ticket");
        VBox cancelPanel = new VBox(8, cancelTitle, cancelBody, new HBox(10, confirmCancel, keepTicket));
        cancelPanel.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        cancelPanel.setVisible(false);
        cancelPanel.setManaged(false);
        final TicketDAO.RefundQuote[] pendingQuote = new TicketDAO.RefundQuote[1];
        final String[] pendingCode = new String[1];
        final boolean[] cancelling = new boolean[1];

        Runnable hideCancelPanel = () -> {
            pendingQuote[0] = null;
            pendingCode[0] = null;
            cancelPanel.setVisible(false);
            cancelPanel.setManaged(false);
            confirmCancel.setDisable(false);
            keepTicket.setDisable(false);
        };
        keepTicket.setOnAction(event -> {
            hideCancelPanel.run();
            cancelNote.setText("Ticket kept.");
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldTicket, selected) -> hideCancelPanel.run());

        cancelButton.setOnAction(event -> {
            Ticket selectedTicket = table.getSelectionModel().getSelectedItem();
            if (selectedTicket == null || cancelling[0]) {
                cancelNote.setText("Select a ticket first.");
                return;
            }
            java.time.LocalDateTime now = java.time.LocalDateTime.now(DateFormats.ZONE);
            String shown = TicketValidityService.displayStatus(
                    selectedTicket.getTicketStatus(),
                    selectedTicket.getBookedAt(),
                    selectedTicket.getExpiresAt(),
                    now);
            if (!"BOOKED".equals(shown)) {
                hideCancelPanel.run();
                cancelNote.setText("Only a BOOKED ticket inside its 150-minute validity can be cancelled.");
                return;
            }
            cancelButton.setDisable(true);
            cancelNote.setText("Checking the stored booking time…");
            String code = selectedTicket.getTicketCode();
            Task<TicketDAO.RefundQuote> previewTask = new Task<>() {
                @Override
                protected TicketDAO.RefundQuote call() throws Exception {
                    return ticketDAO.previewCancel(
                            passengerId, code, java.time.LocalDateTime.now(DateFormats.ZONE));
                }
            };
            previewTask.setOnSucceeded(done -> {
                cancelButton.setDisable(false);
                TicketDAO.RefundQuote quote = previewTask.getValue();
                java.time.LocalDateTime reviewedAt = java.time.LocalDateTime.now(DateFormats.ZONE);
                pendingQuote[0] = quote;
                pendingCode[0] = code;
                if (quote == null || !quote.cancellable() || quote.refund() == null) {
                    hideCancelPanel.run();
                    cancelNote.setText(quote == null ? "This ticket cannot be cancelled." : quote.message());
                    return;
                }
                String chargeLabel = quote.refund().signum() > 0 ? "Cancellation Charge (20%)" : "Cancellation Charge";
                cancelBody.setText(
                        "Ticket Fare: " + AdminDisplay.rupees(quote.fare())
                        + "\nBooking Time: " + DateFormats.journeyTime(quote.bookedAt())
                        + "\nCancellation Time: " + DateFormats.journeyTime(reviewedAt)
                        + "\nTime Since Booking: " + RefundRules.elapsedLabel(quote.bookedAt(), reviewedAt)
                        + "\n" + chargeLabel + ": " + AdminDisplay.rupees(quote.charge())
                        + "\nRefund to MetroCard: " + AdminDisplay.rupees(quote.refund())
                        + "\nRefund Method: MetroCard");
                cancelNote.setText("");
                confirmCancel.setDisable(false);
                cancelPanel.setVisible(true);
                cancelPanel.setManaged(true);
            });
            previewTask.setOnFailed(done -> {
                cancelButton.setDisable(false);
                hideCancelPanel.run();
                cancelNote.setText("Unable to preview this cancellation.");
            });
            Thread previewWorker = new Thread(previewTask, "ticket-refund-preview");
            previewWorker.setDaemon(true);
            previewWorker.start();
        });

        confirmCancel.setOnAction(event -> {
            TicketDAO.RefundQuote quote = pendingQuote[0];
            String code = pendingCode[0];
            if (quote == null || code == null || cancelling[0] || quote.refund() == null) {
                return;
            }
            cancelling[0] = true;
            confirmCancel.setDisable(true);
            keepTicket.setDisable(true);
            cancelButton.setDisable(true);
            cancelNote.setText("Cancelling…");
            BigDecimal expected = quote.refund();
            Task<TicketDAO.RefundOutcome> cancelTask = new Task<>() {
                @Override
                protected TicketDAO.RefundOutcome call() throws Exception {
                    return ticketDAO.cancelWithRefund(
                            passengerId,
                            code,
                            java.time.LocalDateTime.now(DateFormats.ZONE),
                            expected,
                            user == null ? null : user.getUserId());
                }
            };
            cancelTask.setOnSucceeded(done -> {
                cancelling[0] = false;
                cancelButton.setDisable(false);
                TicketDAO.RefundOutcome outcome = cancelTask.getValue();
                hideCancelPanel.run();
                cancelNote.setText(outcome == null
                        ? "Ticket could not be cancelled."
                        : outcome.message());
                if (outcome != null && outcome.cancelled()) {
                    refreshTickets.run();
                    refreshOverview();
                }
            });
            cancelTask.setOnFailed(done -> {
                cancelling[0] = false;
                cancelButton.setDisable(false);
                hideCancelPanel.run();
                cancelNote.setText("Cancellation was rolled back. The ticket and MetroCard balance were not changed.");
            });
            Thread worker = new Thread(cancelTask, "ticket-refund");
            worker.setDaemon(true);
            worker.start();
        });

        // Step 9: Layout
        HBox buttonBox = new HBox(
                10,
                planButton,
                refreshButton,
                detailsButton,
                cancelButton
        );

        VBox content = new VBox(
                15,
                titleLabel,
                countLabel,
                table,
                buttonBox,
                detailPanel,
                cancelPanel,
                cancelNote
        );

        content.setPadding(
                new Insets(20)
        );

        content.setStyle(
                "-fx-background-color: #f8fafc;"
        );

        VBox.setVgrow(
                table,
                Priority.ALWAYS
        );

        showWorkspace(content, navTickets);

    } catch (SQLException e) {

        e.printStackTrace();

        showMessage(
                "Database Error",
                "Unable to load your tickets. Please try again."
        );
    }
}

@FXML
private void handleValidateTicket() {

    if (user == null) {
        showMessage("Ticket Validation", "Please log in again.");
        return;
    }

    TextField codeField = new TextField();
    codeField.setPromptText("Ticket code");
    Label result = new Label("Read-only check. This does not mark a ticket as USED.");
    result.setWrapText(true);
    Button validate = new Button("Validate Ticket");
    validate.setOnAction(event -> {
        String ticketCode = codeField.getText() == null ? "" : codeField.getText().trim();
        if (ticketCode.isEmpty()) {
            result.setText("Enter a ticket code.");
            return;
        }
        try {
            Ticket ticket = new TicketDAO().validateTicket(ticketCode);
            int passengerId = requirePassengerId();
            if (ticket == null || ticket.getPassengerId() != passengerId) {
                result.setText("No ticket was found with this Ticket Code for your account.");
                return;
            }
            String status = TicketValidityService.displayStatus(
                    ticket.getTicketStatus(),
                    ticket.getBookedAt(),
                    ticket.getExpiresAt(),
                    java.time.LocalDateTime.now());
            boolean valid = TicketValidityService.eligibleForEntry(
                    ticket.getTicketStatus(),
                    ticket.getBookedAt(),
                    ticket.getExpiresAt(),
                    java.time.LocalDateTime.now());
            result.setText(
                    "Ticket Code: " + ticket.getTicketCode()
                    + "\nJourney: " + DisplayIds.journey(ticket.getJourneyId())
                    + "\nRoute: " + ticket.getRouteName()
                    + "\nSource: " + ticket.getSourceStation()
                    + "\nDestination: " + ticket.getDestinationStation()
                    + "\nFare: " + AdminDisplay.rupees(ticket.getFare())
                    + "\nStatus: " + status
                    + "\nResult: " + (valid ? "VALID (BOOKED)" : "Not currently valid for travel")
                    + "\nThis check did not consume the ticket.");
        } catch (SQLException error) {
            result.setText("Unable to validate the ticket.");
        }
    });
    VBox page = new VBox(12,
            new Label("Ticket Validation"),
            new Label("Only tickets belonging to the signed-in passenger are shown."),
            codeField,
            validate,
            result);
    page.setPadding(new Insets(20));
    showWorkspace(page, navValidate);
}


@FXML
private void handleMyMetroCard() {

    if (user == null) {
        showMessage("Metro Card", "Please log in again.");
        return;
    }

    MetroCardDAO cardDAO = new MetroCardDAO();

    final int passengerId;

    try {
        passengerId = requirePassengerId();
    } catch (SQLException e) {
        e.printStackTrace();
        showMessage("Database Error",
                "Unable to find your passenger profile.");
        return;
    }

    Label cardNumberLabel = new Label("Card Number: Not issued");
    Label balanceLabel = new Label("Balance: ₹0.00");
    Label statusLabel = new Label("Status: No Card");
    Label issuedLabel = new Label("Issued: —");
    Label issueNote = new Label();
    issueNote.setWrapText(true);
    issueNote.getStyleClass().add("page-sub");

    Button issueButton = new Button("Issue Metro Card");
    issueButton.getStyleClass().add("ghost-button");
    Button rechargeButton = new Button("Recharge");
    rechargeButton.getStyleClass().add("primary-button");
    Button historyButton = new Button("Transaction History");
    historyButton.getStyleClass().add("ghost-button");
    Button refreshButton = new Button("Refresh");
    refreshButton.getStyleClass().add("ghost-button");

    MetroCard[] currentCard = new MetroCard[1];

    Runnable refreshCard = () -> {
        try {
            MetroCard card = cardDAO.getCardByPassenger(passengerId);
            currentCard[0] = card;

            if (card == null) {
                cardNumberLabel.setText("No MetroCard issued");
                balanceLabel.setText("Balance: —");
                statusLabel.setText("Status: None");
                issuedLabel.setText("Issued: —");
                issueNote.setText("Issue a card to pay fares in this academic simulation.");
                issueButton.setDisable(false);
                rechargeButton.setDisable(true);
                historyButton.setDisable(true);
            } else {
                cardNumberLabel.setText("Card " + OperationsDAO.mask(card.getCardNumber()));
                balanceLabel.setText(AdminDisplay.rupees(card.getBalance()));
                statusLabel.setText("Status: " + card.getCardStatus());
                issuedLabel.setText("Issued: " + DateFormats.dateTime(card.getIssuedAt()));
                issueNote.setText("A card already exists for this passenger. Issuing another card is disabled so the stored balance is not replaced.");
                issueButton.setDisable(true);
                boolean active = "ACTIVE".equalsIgnoreCase(card.getCardStatus());
                rechargeButton.setDisable(!active);
                historyButton.setDisable(false);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showMessage("Database Error",
                    "Unable to load Metro Card details.");
        }
    };

    issueButton.setOnAction(event -> {

        if (currentCard[0] != null) {
            showMessage("Metro Card",
                    "You already have a Metro Card.");
            return;
        }

        try {
            MetroCard card = cardDAO.issueCard(passengerId);

            if (card != null) {
                showMessage("Success",
                        "Metro Card issued successfully!\n"
                        + "Card Number: " + OperationsDAO.mask(card.getCardNumber()));
                refreshCard.run();
            }

        } catch (SQLException e) {
            e.printStackTrace();
            showMessage("Card Issuance Failed",
                    "Unable to issue your Metro Card.\n"
                    + e.getMessage());
        }
    });

    rechargeButton.setOnAction(event -> handleRecharge());

    historyButton.setOnAction(event -> handleTransactionHistory());

    refreshButton.setOnAction(event -> refreshCard.run());

    VBox cardVisual = new VBox(8, cardNumberLabel, balanceLabel, statusLabel, issuedLabel);
    cardVisual.getStyleClass().add("metro-card");
    Label heading = new Label("My MetroCard");
    heading.getStyleClass().add("page-title");
    Label sub = new Label("Read-only card overview. Simulated recharge is a separate page.");
    sub.getStyleClass().add("page-sub");
    HBox actions = new HBox(10, rechargeButton, historyButton, refreshButton, issueButton);
    VBox content = new VBox(16, heading, sub, cardVisual, issueNote, actions);
    content.setPadding(new Insets(8));
    refreshCard.run();
    showWorkspace(content, navCard);
}

    @FXML
    private void handleMyJourneys() {
        if (user == null) {
            showMessage("My Journeys", "Please log in again.");
            return;
        }
        final int passengerId;
        try {
            passengerId = requirePassengerId();
        } catch (SQLException error) {
            showMessage("My Journeys", "Unable to load journeys.");
            return;
        }
        Label heading = new Label("My Journeys");
        heading.getStyleClass().add("page-title");
        Label listStatus = new Label("Loading journeys…");
        listStatus.setWrapText(true);
        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("ghost-button");
        TableView<JourneyDAO.JourneyHistoryRow> table = new TableView<>();
        table.setPlaceholder(new Label("No saved journeys."));
        Label details = new Label("Select a journey to see its stop sequence and ticket.");
        details.setWrapText(true);
        VBox box = new VBox(12, heading, listStatus, refresh, table, details);
        box.setPadding(new Insets(8));
        VBox.setVgrow(table, Priority.ALWAYS);
        showWorkspace(box, navJourneys);

        Runnable loadDetails = () -> {
            JourneyDAO.JourneyHistoryRow row = table.getSelectionModel().getSelectedItem();
            if (row == null) {
                details.setText("Select a journey to see its stop sequence and ticket.");
                return;
            }
            details.setText("Loading journey details…");
            javafx.concurrent.Task<JourneyDAO.JourneyDetail> task = new javafx.concurrent.Task<>() {
                @Override
                protected JourneyDAO.JourneyDetail call() throws Exception {
                    return new JourneyDAO().journeyDetail(passengerId, row.journeyId());
                }
            };
            task.setOnSucceeded(event -> details.setText(formatJourneyDetail(task.getValue())));
            task.setOnFailed(event -> details.setText("Journey details are unavailable."));
            Thread worker = new Thread(task, "journey-detail");
            worker.setDaemon(true);
            worker.start();
        };
        table.getSelectionModel().selectedItemProperty().addListener(
                (obs, previous, selected) -> loadDetails.run());

        Runnable loadRows = () -> {
            listStatus.setText("Loading journeys…");
            refresh.setDisable(true);
            javafx.concurrent.Task<List<JourneyDAO.JourneyHistoryRow>> task =
                    new javafx.concurrent.Task<>() {
                        @Override
                        protected List<JourneyDAO.JourneyHistoryRow> call() throws Exception {
                            return new JourneyDAO().getJourneyHistoryByPassenger(passengerId);
                        }
                    };
            task.setOnSucceeded(event -> {
                List<JourneyDAO.JourneyHistoryRow> journeys = task.getValue();
                table.setItems(FXCollections.observableArrayList(journeys));
                table.setPrefHeight(Math.min(360, 80 + Math.max(1, journeys.size()) * 36));
                listStatus.setText(journeys.isEmpty()
                        ? "No saved journeys for this passenger."
                        : journeys.size() + " saved journeys. Planned rows have no gate times until an admin admits the ticket.");
                refresh.setDisable(false);
            });
            task.setOnFailed(event -> {
                listStatus.setText("Unable to load journeys.");
                refresh.setDisable(false);
            });
            Thread worker = new Thread(task, "journey-history");
            worker.setDaemon(true);
            worker.start();
        };
        refresh.setOnAction(event -> loadRows.run());
        TableColumn<JourneyDAO.JourneyHistoryRow, String> id = new TableColumn<>("Journey ID");
        id.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        DisplayIds.journey(data.getValue().journeyId())));
        TableColumn<JourneyDAO.JourneyHistoryRow, String> source = new TableColumn<>("Source");
        source.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().source()));
        TableColumn<JourneyDAO.JourneyHistoryRow, String> dest = new TableColumn<>("Destination");
        dest.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().destination()));
        TableColumn<JourneyDAO.JourneyHistoryRow, String> route = new TableColumn<>("Route");
        route.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().routeName() == null ? "—" : data.getValue().routeName()));
        TableColumn<JourneyDAO.JourneyHistoryRow, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().status()));
        TableColumn<JourneyDAO.JourneyHistoryRow, String> started = new TableColumn<>("Started At");
        started.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        DateFormats.journeyTime(data.getValue().startedAt())));
        TableColumn<JourneyDAO.JourneyHistoryRow, String> completed = new TableColumn<>("Completed At");
        completed.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        DateFormats.journeyTime(data.getValue().completedAt())));
        table.getColumns().addAll(id, source, dest, route, status, started, completed);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        loadRows.run();
    }

    private static String formatJourneyDetail(JourneyDAO.JourneyDetail detail) {
        if (detail == null) {
            return "This journey is not available for the signed-in passenger.";
        }
        StringBuilder text = new StringBuilder();
        text.append("Status: ").append(detail.status() == null ? "—" : detail.status());
        text.append("\nStarted: ").append(DateFormats.journeyTime(detail.startedAt()));
        text.append("\nCompleted: ").append(DateFormats.journeyTime(detail.completedAt()));
        text.append("\nTicket: ");
        if (detail.ticketCode() == null) {
            text.append("none");
        } else {
            text.append(detail.ticketCode())
                    .append(" · ")
                    .append(detail.ticketStatus() == null ? "—" : detail.ticketStatus());
        }
        text.append("\nStops:");
        if (detail.stops() == null || detail.stops().isEmpty()) {
            text.append("\nThe saved route has no stored stop sequence.");
        } else {
            for (String stop : detail.stops()) {
                text.append("\n").append(stop);
            }
        }
        return text.toString();
    }

    @FXML
    private void handleTransactionHistory() {
        if (user == null) {
            showMessage("Transactions", "Please log in again.");
            return;
        }
        try {
            int passengerId = requirePassengerId();
            MetroCardDAO cardDAO = new MetroCardDAO();
            MetroCard card = cardDAO.getCardByPassenger(passengerId);
            if (card == null) {
                VBox box = new VBox(12,
                        new Label("Transaction History"),
                        new Label("No MetroCard is issued for this passenger yet."));
                box.setPadding(new Insets(20));
                showWorkspace(box, navHistory);
                return;
            }
            if (card.getPassengerId() != passengerId) {
                showMessage("Transactions", "This card does not belong to the signed-in passenger.");
                return;
            }
            TableView<CardTransaction> table = new TableView<>();
            TableColumn<CardTransaction, String> ref = new TableColumn<>("Reference");
            ref.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            "TXN-" + String.format("%06d", data.getValue().transactionId())));
            TableColumn<CardTransaction, String> type = new TableColumn<>("Transaction Type");
            type.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(data.getValue().type()));
            TableColumn<CardTransaction, String> amount = new TableColumn<>("Amount");
            amount.getStyleClass().add("money-cell");
            amount.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            AdminDisplay.ledgerAmount(
                                    data.getValue().type(), data.getValue().amount())));
            TableColumn<CardTransaction, String> status = new TableColumn<>("Status");
            status.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty("Posted"));
            TableColumn<CardTransaction, String> when = new TableColumn<>("Date/time");
            when.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            DateFormats.dateTime(data.getValue().time())));
            TableColumn<CardTransaction, String> ticket = new TableColumn<>("Related Ticket");
            ticket.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            data.getValue().ticketId() == null
                                    ? "—"
                                    : String.valueOf(data.getValue().ticketId())));
            table.getColumns().addAll(ref, when, type, amount, ticket, status);
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            List<CardTransaction> history = cardDAO.listTransactions(card.getCardId());
            table.setItems(FXCollections.observableArrayList(history));
            table.setPlaceholder(new Label(
                    "No stored transactions. Opening-balance rows are not invented if they were never recorded."));
            Label title = new Label("MetroCard transactions");
            title.getStyleClass().add("page-title");
            Label note = new Label("Card " + OperationsDAO.mask(card.getCardNumber())
                    + "  ·  Simulated amounts in INR");
            note.getStyleClass().add("page-sub");
            javafx.scene.layout.FlowPane totals = new javafx.scene.layout.FlowPane(12, 12);
            for (String key : List.of("Balance", "RECHARGE", "FARE_DEDUCTION", "REFUND")) {
                java.math.BigDecimal value = key.equals("Balance") ? card.getBalance()
                        : history.stream().filter(row -> key.equals(row.type()))
                                .map(CardTransaction::amount)
                                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                String caption = switch (key) {
                    case "RECHARGE" -> "Total recharged";
                    case "FARE_DEDUCTION" -> "Fares paid";
                    case "REFUND" -> "Refunds credited";
                    default -> "Current balance";
                };
                Label name = new Label(caption);
                name.getStyleClass().add("kpi-label");
                Label amountLabel = new Label(AdminDisplay.rupees(value));
                amountLabel.getStyleClass().add("kpi-value");
                VBox tile = new VBox(5, name, amountLabel);
                tile.getStyleClass().add("kpi-card");
                totals.getChildren().add(tile);
            }
            table.setPrefHeight(Math.min(460, 80 + Math.max(1, history.size()) * 40));
            VBox box = new VBox(16, title, note, totals, table);
            box.setPadding(new Insets(20));
            showWorkspace(box, navHistory);
        } catch (SQLException error) {
            showMessage("Transactions", "Unable to load transaction history.");
        }
    }

    @FXML
    private void handleRecharge() {
        if (user == null) {
            showMessage("Recharge", "Please log in again.");
            return;
        }
        try {
            int passengerId = requirePassengerId();
            MetroCardDAO cardDAO = new MetroCardDAO();
            MetroCard card = cardDAO.getCardByPassenger(passengerId);
            if (card == null) {
                Button openCard = new Button("My MetroCard");
                openCard.getStyleClass().add("primary-button");
                openCard.setOnAction(event -> handleMyMetroCard());
                showWorkspace(EmptyStates.panel(
                        "No MetroCard to recharge",
                        "Issue a MetroCard first. This page does not create a replacement card.",
                        openCard), navRecharge);
                return;
            }
            Label heading = new Label("Simulated Recharge");
            heading.getStyleClass().add("page-title");
            Label sub = new Label(
                    "Academic simulation only. Money is not collected from a payment gateway. "
                    + "Amount limits: ₹1.00 to ₹10,000.00.");
            sub.setWrapText(true);
            sub.getStyleClass().add("page-sub");
            Label summary = new Label(
                    "Card " + OperationsDAO.mask(card.getCardNumber())
                    + "  ·  " + card.getCardStatus()
                    + "  ·  Available " + AdminDisplay.rupees(card.getBalance()));
            TextField amountField = new TextField();
            amountField.setPromptText("Recharge amount");
            HBox chips = new HBox(8);
            for (String chip : List.of("100", "200", "500", "1000")) {
                Button button = new Button("₹" + chip);
                button.getStyleClass().add("chip-button");
                button.setOnAction(event -> amountField.setText(chip + ".00"));
                chips.getChildren().add(button);
            }
            Label status = new Label();
            status.setWrapText(true);
            Button recharge = new Button("Simulated Recharge");
            recharge.getStyleClass().add("primary-button");
            Button cancel = new Button("Cancel");
            cancel.getStyleClass().add("ghost-button");
            cancel.setOnAction(event -> handleMyMetroCard());
            final boolean[] submitting = {false};
            amountField.textProperty().addListener((obs, before, after) -> {
                recharge.setUserData(null);
                status.setText("");
            });
            recharge.setOnAction(event -> {
                if (submitting[0]) {
                    return;
                }
                try {
                    BigDecimal amount = RechargeRules.parse(amountField.getText());
                    BigDecimal expected = RechargeRules.expectedBalance(card.getBalance(), amount);
                    if (!"CONFIRM_RECHARGE".equals(recharge.getUserData())) {
                        status.setText(
                                "Confirm simulated credit (no real payment)\nAmount: "
                                + AdminDisplay.rupees(amount)
                                + "\nExisting: " + AdminDisplay.rupees(card.getBalance())
                                + "\nExpected after commit: " + AdminDisplay.rupees(expected)
                                + "\nPress Simulated Recharge again to commit.");
                        recharge.setUserData("CONFIRM_RECHARGE");
                        return;
                    }
                    recharge.setUserData(null);
                    submitting[0] = true;
                    recharge.setDisable(true);
                    boolean ok = cardDAO.recharge(card.getCardId(), passengerId, amount);
                    if (ok) {
                        status.setText("Recharge committed. Refreshing card…");
                        handleTransactionHistory();
                    }
                } catch (IllegalArgumentException | ArithmeticException error) {
                    status.setText(error.getMessage());
                    submitting[0] = false;
                    recharge.setDisable(false);
                } catch (SQLException error) {
                    status.setText(error.getMessage() == null
                            ? "Recharge was not committed."
                            : error.getMessage());
                    submitting[0] = false;
                    recharge.setDisable(false);
                }
            });
            VBox page = new VBox(12, heading, sub, summary,
                    labeled("Amount (₹)", amountField), chips,
                    new HBox(10, recharge, cancel), status);
            page.setPadding(new Insets(8));
            showWorkspace(page, navRecharge);
        } catch (SQLException error) {
            showMessage("Recharge", "Unable to load MetroCard.");
        }
    }

    @FXML
    private void handleTrainStatus() {
        Label heading = new Label("Train Status");
        heading.getStyleClass().add("page-title");
        Label note = new Label(
                "Simulated train movements for academic demonstration. Not official Delhi Metro live tracking. "
                + "Passengers cannot start or stop the simulation.");
        note.setWrapText(true);
        note.getStyleClass().add("page-sub");
        try {
            List<SimulationDAO.TrainLocation> rows = new SimulationDAO().listTrainLocations();
            if (rows.isEmpty()) {
                showWorkspace(new VBox(12, heading, note, EmptyStates.panel(
                        "No trains have been added to the simulation.",
                        "Last reached station is stored as trains.current_station_id after an admin simulation move.",
                        null)), navTrainStatus);
                return;
            }
            TableView<SimulationDAO.TrainLocation> table = new TableView<>();
            TableColumn<SimulationDAO.TrainLocation, String> number = new TableColumn<>("Train Number");
            number.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(data.getValue().trainNumber()));
            TableColumn<SimulationDAO.TrainLocation, String> route = new TableColumn<>("Name");
            route.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(data.getValue().trainName()));
            TableColumn<SimulationDAO.TrainLocation, String> last = new TableColumn<>("Last reached station");
            last.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            data.getValue().lastStation() == null
                                    ? "Not reported"
                                    : data.getValue().lastStation()));
            TableColumn<SimulationDAO.TrainLocation, String> state = new TableColumn<>("Simulated state");
            state.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(data.getValue().status()));
            table.getColumns().addAll(number, route, last, state);
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            table.setItems(FXCollections.observableArrayList(rows));
            table.setPrefHeight(Math.min(320, 80 + rows.size() * 36));
            VBox page = new VBox(12, heading, note, table);
            showWorkspace(page, navTrainStatus);
        } catch (SQLException error) {
            showWorkspace(new VBox(12, heading, note,
                    new Label("Train status is unavailable until the database can be read.")), navTrainStatus);
        }
    }

    @FXML
    private void handleExploreMap() {
        try {
            NetworkGraph graph = new MetroNetworkDAO().loadGraph();
            MetroMapView map = new MetroMapView();
            map.show(graph);
            showWorkspace(map, navExploreMap);
        } catch (SQLException error) {
            showWorkspace(EmptyStates.panel(
                    "Map unavailable",
                    "The schematic map could not load the current network.",
                    null), navExploreMap);
        }
    }

    @FXML
    private void handlePassengerTimetable() {
        Label heading = new Label("Metro Timetable");
        heading.getStyleClass().add("page-title");
        Label note = new Label("DEMO SCHEDULE · SIMULATED ETA · NOT LIVE DMRC DATA");
        note.getStyleClass().add("status-warn");
        try {
            MetroNetworkDAO dao = new MetroNetworkDAO();
            ComboBox<MetroNetworkDAO.LineRow> lines = new ComboBox<>();
            lines.getItems().addAll(dao.listLines());
            LineSelectors.decorate(lines);
            ComboBox<String> direction = new ComboBox<>();
            direction.getItems().addAll("Forward", "Reverse");
            direction.setValue("Forward");
            TableView<com.metromind.network.TimetableGenerator.StopTime> table = new TableView<>();
            TableColumn<com.metromind.network.TimetableGenerator.StopTime, String> stop = new TableColumn<>("Stop");
            stop.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            String.valueOf(data.getValue().stopOrder())));
            TableColumn<com.metromind.network.TimetableGenerator.StopTime, String> station = new TableColumn<>("Station");
            station.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(data.getValue().stationName()));
            TableColumn<com.metromind.network.TimetableGenerator.StopTime, String> arr = new TableColumn<>("Arrival");
            arr.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            data.getValue().arrival() == null ? "—" : data.getValue().arrival().toString()));
            TableColumn<com.metromind.network.TimetableGenerator.StopTime, String> dep = new TableColumn<>("Departure");
            dep.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                            data.getValue().departure() == null ? "—" : data.getValue().departure().toString()));
            table.getColumns().addAll(stop, station, arr, dep);
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            Runnable loadTimes = () -> {
                MetroNetworkDAO.LineRow line = lines.getValue();
                if (line == null) {
                    return;
                }
                try {
                    var stops = dao.listStops(line.lineId());
                    if (stops.size() < 2) {
                        table.setItems(FXCollections.observableArrayList());
                        table.setPlaceholder(new Label("This line does not have enough stops for a timetable."));
                        return;
                    }
                    java.time.LocalTime start = "MAGENTA".equals(line.lineCode())
                            ? java.time.LocalTime.of(8, 5)
                            : java.time.LocalTime.of(8, 0);
                    table.setItems(FXCollections.observableArrayList(
                            new com.metromind.network.TimetableGenerator()
                                    .generateFromStops(stops, start, "Reverse".equals(direction.getValue()))));
                } catch (Exception error) {
                    table.setPlaceholder(new Label(error.getMessage() == null
                            ? "Timetable unavailable"
                            : error.getMessage()));
                }
            };
            lines.valueProperty().addListener((obs, old, line) -> loadTimes.run());
            direction.valueProperty().addListener((obs, old, value) -> loadTimes.run());
            if (!lines.getItems().isEmpty()) {
                lines.getSelectionModel().selectFirst();
            }
            VBox page = new VBox(12, heading, note, lines, direction, table);
            showWorkspace(page, navTimetable);
        } catch (SQLException error) {
            showWorkspace(new VBox(12, heading, note,
                    new Label("Timetable tables are not available until the metro line migration is applied.")),
                    navTimetable);
        }
    }

    @FXML
    private void handleLogout() {
        this.user = null;
        this.passengerSession = null;
        if (welcomeLabel != null) {
            MetroMindNavigation.goToLogin(welcomeLabel);
        }
    }

    private void showMessage(String title, String message) {
        Label banner = new Label(title + "\n" + (message == null ? "" : message));
        banner.setWrapText(true);
        banner.getStyleClass().add("status-warn");
        showWorkspace(new VBox(12, banner), activeNav);
    }

    private void showPostPlanCheckout(
            VBox afterSave,
            Label statusLabel,
            int passengerId,
            int journeyId,
            TravelItinerary itinerary) {

        afterSave.getChildren().clear();
        Label prompt = new Label("Would you like to book a ticket for this journey?");
        prompt.setWrapText(true);
        String fareText;
        java.math.BigDecimal fare;
        try {
            fare = new FareService().calculateFare(itinerary.academicKm());
            fareText = AdminDisplay.rupees(fare);
        } catch (IllegalArgumentException error) {
            fare = null;
            fareText = "unavailable";
        }
        String balanceText = "unavailable";
        String afterText = "—";
        try {
            MetroCard card = new MetroCardDAO().getCardByPassenger(passengerId);
            if (card == null) {
                balanceText = "No MetroCard issued";
            } else {
                balanceText = AdminDisplay.rupees(card.getBalance())
                        + " (" + card.getCardStatus() + ")";
                if (fare != null && card.getBalance() != null) {
                    afterText = AdminDisplay.rupees(card.getBalance().subtract(fare));
                }
            }
        } catch (SQLException ignored) {
            balanceText = "Unable to read MetroCard";
        }
        Label quote = new Label(
                itinerary.stationNames().get(0) + " → "
                + itinerary.stationNames().get(itinerary.stationNames().size() - 1)
                + "\n" + String.join(" → ", itinerary.lines())
                + "\nFare: " + fareText
                + "\nMetroCard balance: " + balanceText
                + "\nBalance after payment: " + afterText
                + "\nTicket validity: 2 hours 30 minutes from booking."
                + "\n" + BookingPolicy.CANCELLATION_NOTE);
        quote.setWrapText(true);
        quote.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        Button yes = new Button("Yes, Pay & Book Ticket");
        yes.getStyleClass().add("primary-button");
        Button no = new Button("No, Book Later");
        no.getStyleClass().add("ghost-button");
        java.math.BigDecimal quotedFare = fare;
        yes.setOnAction(event -> {
            yes.setDisable(true);
            no.setDisable(true);
            try {
                MetroCard card = new MetroCardDAO().getCardByPassenger(passengerId);
                if (card == null) {
                    statusLabel.setText("Please issue your MetroCard before booking.");
                    yes.setDisable(false);
                    no.setDisable(false);
                    return;
                }
                if (!"ACTIVE".equalsIgnoreCase(card.getCardStatus())) {
                    statusLabel.setText("Your MetroCard is not active.");
                    yes.setDisable(false);
                    no.setDisable(false);
                    return;
                }
                if (quotedFare == null) {
                    statusLabel.setText("Fare could not be calculated.");
                    yes.setDisable(false);
                    no.setDisable(false);
                    return;
                }
                if (card.getBalance().compareTo(quotedFare) < 0) {
                    statusLabel.setText("Insufficient balance. Required "
                            + AdminDisplay.rupees(quotedFare)
                            + " · available "
                            + AdminDisplay.rupees(card.getBalance())
                            + " · shortfall "
                            + AdminDisplay.rupees(quotedFare.subtract(card.getBalance())));
                    Button recharge = new Button("Recharge");
                    recharge.getStyleClass().add("primary-button");
                    recharge.setOnAction(click -> handleRecharge());
                    afterSave.getChildren().add(recharge);
                    yes.setDisable(false);
                    no.setDisable(false);
                    return;
                }
                Ticket ticket = new TicketDAO().bookTicketWithMetroCard(
                        passengerId, journeyId, card.getCardId(), quotedFare);
                statusLabel.setText(
                        "Your ticket is booked!\nTicket Code: " + ticket.getTicketCode()
                        + "\nJourney: " + DisplayIds.journey(journeyId)
                        + "\nFare Paid: " + AdminDisplay.rupees(ticket.getFare())
                        + "\nValid until: " + DateFormats.dateTime(ticket.getExpiresAt())
                        + "\nStatus: " + ticket.getTicketStatus());
                Button myTickets = new Button("View My Ticket");
                myTickets.getStyleClass().add("primary-button");
                myTickets.setOnAction(click -> handleMyTickets());
                afterSave.getChildren().setAll(myTickets);
            } catch (SQLException | IllegalArgumentException error) {
                statusLabel.setText(error.getMessage() == null
                        ? "Booking did not complete. No extra charge was applied if the transaction rolled back."
                        : error.getMessage());
                yes.setDisable(false);
                no.setDisable(false);
            }
        });
        no.setOnAction(event -> {
            statusLabel.setText("Journey kept as PLANNED. No ticket was created and no fare was deducted.");
            Button journeys = new Button("My Journeys");
            journeys.getStyleClass().add("ghost-button");
            journeys.setOnAction(click -> handleMyJourneys());
            afterSave.getChildren().setAll(journeys);
        });
        afterSave.getChildren().setAll(new VBox(8, prompt, quote, new HBox(10, yes, no)));
    }

    private String journeyChoiceLabel(Journey journey) {
        String label = journey.getSourceStation()
                + " → "
                + journey.getDestinationStation();
        if (journey.getJourneyId() != null) {
            label += "  (" + DisplayIds.journey(journey.getJourneyId()) + ")";
        }
        return label;
    }

}
