package com.metromind.controller;

import com.metromind.dao.TicketDAO;
import com.metromind.model.Ticket;
import com.metromind.model.User;

import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import com.metromind.dao.JourneyDAO;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextField;
import java.util.Optional;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.stage.Stage;
import java.sql.SQLException;
import javafx.scene.control.Alert;
import com.metromind.dao.TrainDAO;
import com.metromind.model.Train;
import com.metromind.MetroMindApp;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.util.Duration;

import java.time.LocalDateTime;

import com.metromind.dao.DashboardDAO;
import com.metromind.dao.OperationsDAO;
import com.metromind.dao.SimulationDAO;
import com.metromind.dao.MetroNetworkDAO;
import com.metromind.network.LineStop;
import com.metromind.network.TimetableGenerator;
import com.metromind.ui.MetroMapView;
import com.metromind.ui.LineSelectors;
import java.time.LocalTime;
import com.metromind.model.DashboardOverview;
import com.metromind.util.AdminDisplay;
import com.metromind.util.DisplayIds;
import com.metromind.util.DateFormats;
import com.metromind.service.NetworkManagementService;
import com.metromind.service.TicketValidityService;
import com.metromind.dao.UserDAO;

public class AdminDashboardController {

    @FXML
    private BorderPane adminRoot;
    @FXML
    private Label welcomeLabel;
    @FXML
    private Label sessionUserLabel;
    @FXML
    private Label clockLabel;
    @FXML
    private Label overviewStatusLabel;
    @FXML
    private Label kpiStations;
    @FXML
    private Label kpiStationsNote;
    @FXML
    private Label kpiRoutes;
    @FXML
    private Label kpiRoutesNote;
    @FXML
    private Label kpiTrains;
    @FXML
    private Label kpiPassengers;
    @FXML
    private Label kpiTicketsToday;
    @FXML
    private Label kpiBooked;
    @FXML
    private Label kpiTicketFare;
    @FXML
    private Label kpiCardFare;
    @FXML
    private Label kpiRecharge;
    @FXML
    private Label kpiMaintenance;
    @FXML
    private Label kpiEmergencies;
    @FXML
    private ListView<String> recentTicketsList;
    @FXML
    private ListView<String> trainStatusList;
    @FXML
    private ScrollPane overviewPane;
    @FXML
    private VBox noticePane;
    @FXML
    private Label noticeTitle;
    @FXML
    private Label noticeBody;
    @FXML
    private StackPane contentHost;
    @FXML
    private ScrollPane moduleHost;
    @FXML private Button navDashboard;
    @FXML private Button navStations;
    @FXML private Button navNetworkMap;
    @FXML private Button navMetroLines;
    @FXML private Button navLineStations;
    @FXML private Button navInterchanges;
    @FXML private Button navTimetables;
    @FXML private Button navPlatforms;
    @FXML private Button navRoutes;
    @FXML private Button navRouteStations;
    @FXML private Button navTrains;
    @FXML private Button navPassengers;
    @FXML private Button navJourneys;
    @FXML private Button navBookings;
    @FXML private Button navValidate;
    @FXML private Button navCards;
    @FXML private Button navSimulation;
    @FXML private Button navTrainMonitor;
    @FXML private Button navCrowd;
    @FXML private Button navEmergencies;
    @FXML private Button navMaintenance;
    @FXML private Button navAnalytics;
    @FXML private Button navLogs;
    @FXML private Button navUsers;
    @FXML private Button navBackup;

    private User adminUser;
    private Timeline clock;
    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final OperationsDAO operationsDAO = new OperationsDAO();
    private SimulationController embeddedSimulation;
    private Parent embeddedSimulationRoot;
    private Button activeNav;

    @FXML
    private void initialize() {
        applyAdminTheme();
        startClock();
        if (recentTicketsList != null) {
            recentTicketsList.setPlaceholder(new Label("No tickets stored yet."));
        }
        if (trainStatusList != null) {
            trainStatusList.setPlaceholder(new Label("No trains stored yet."));
        }
    }

    public void setUser(User user) {
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            this.adminUser = null;
            if (sessionUserLabel != null) {
                sessionUserLabel.setText("Administrator sign-in required");
            }
            if (welcomeLabel != null) {
                welcomeLabel.setText("Administrator sign-in required");
            }
            return;
        }
        this.adminUser = user;
        if (sessionUserLabel != null) {
            sessionUserLabel.setText(AdminDisplay.sessionCaption(user.getUsername()));
        }
        if (welcomeLabel != null) {
            welcomeLabel.setText("Operations overview");
        }
        showOverview();
        refreshOverviewAsync();
    }

    private boolean requireAdmin() {
        if (adminUser == null || !"ADMIN".equalsIgnoreCase(adminUser.getRole())) {
            showMessage("Access denied", "Administrator sign-in is required.");
            return false;
        }
        return true;
    }

    // ==========================================
    // 1. MANAGE STATIONS
    // ==========================================

    @FXML
private void handleStations() {
    if (!requireAdmin()) {
        return;
    }

    JourneyDAO journeyDAO = new JourneyDAO();

    TableView<JourneyDAO.Station> table = new TableView<>();

    TableColumn<JourneyDAO.Station, Integer> idColumn =
            new TableColumn<>("Station ID");

    idColumn.setCellValueFactory(
            new PropertyValueFactory<>("stationId")
    );

    TableColumn<JourneyDAO.Station, String> codeColumn =
            new TableColumn<>("Station Code");
    codeColumn.setCellValueFactory(
            new PropertyValueFactory<>("stationCode")
    );

    TableColumn<JourneyDAO.Station, String> nameColumn =
            new TableColumn<>("Station Name");

    nameColumn.setCellValueFactory(
            new PropertyValueFactory<>("stationName")
    );

    TableColumn<JourneyDAO.Station, String> locationColumn =
            new TableColumn<>("Location");

    locationColumn.setCellValueFactory(
            new PropertyValueFactory<>("location")
    );

    TableColumn<JourneyDAO.Station, String> statusColumn =
            new TableColumn<>("Status");

    statusColumn.setCellValueFactory(
            new PropertyValueFactory<>("status")
    );

    table.getColumns().addAll(
            idColumn,
            codeColumn,
            nameColumn,
            locationColumn,
            statusColumn
    );

    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );

    Label title = new Label("Manage Metro Stations");

    title.setStyle(
            "-fx-font-size: 24px;"
            + "-fx-font-weight: bold;"
            + "-fx-text-fill: #0f766e;"
    );

    Label countLabel = new Label();

    Button addButton = new Button("Add Station");
    Button statusButton = new Button("Update Status");
    Button refreshButton = new Button("Refresh");

    Runnable refreshStations = () -> {
        try {
            List<JourneyDAO.Station> stations =
                    journeyDAO.getAllStationsForAdmin();

            table.setItems(
                    FXCollections.observableArrayList(stations)
            );

            countLabel.setText(
                    "Total stations: " + stations.size()
            );

        } catch (SQLException e) {
            e.printStackTrace();

            showMessage(
                    "Database Error",
                    "Unable to load stations."
            );
        }
    };

    TextField codeField = new TextField();
    codeField.setPromptText("Unique station code");
    TextField nameField = new TextField();
    nameField.setPromptText("Public station name");
    TextField locationField = new TextField();
    locationField.setPromptText("Locality");
    ComboBox<String> assignmentBox = new ComboBox<>();
    assignmentBox.getItems().addAll(
            "Add to existing line",
            "Create new metro line",
            "Save station as unassigned");
    assignmentBox.setValue("Add to existing line");
    assignmentBox.setMaxWidth(Double.MAX_VALUE);
    ComboBox<MetroNetworkDAO.LineRow> lineBox = new ComboBox<>();
    LineSelectors.decorate(lineBox);
    lineBox.setPromptText("Metro line");
    lineBox.setMaxWidth(Double.MAX_VALUE);
    ComboBox<String> placementBox = new ComboBox<>();
    placementBox.getItems().addAll("At beginning", "After stop", "Before stop", "At end");
    placementBox.setPromptText("Placement");
    placementBox.setMaxWidth(Double.MAX_VALUE);
    ComboBox<LineStop> neighborBox = new ComboBox<>();
    neighborBox.setPromptText("Neighbour stop");
    neighborBox.setMaxWidth(Double.MAX_VALUE);
    neighborBox.setConverter(new javafx.util.StringConverter<>() {
        @Override
        public String toString(LineStop stop) {
            return stop == null ? "" : stop.stopOrder() + ". " + stop.stationName();
        }

        @Override
        public LineStop fromString(String value) {
            return null;
        }
    });
    TextField travelFromField = new TextField();
    travelFromField.setPromptText("Travel time from previous stop (seconds)");
    TextField travelToField = new TextField();
    travelToField.setPromptText("Travel time to the next stop (seconds)");
    TextField dwellField = new TextField();
    dwellField.setPromptText("Dwell time at this stop (seconds)");
    TextField newLineCode = new TextField();
    newLineCode.setPromptText("New line code");
    TextField newLineName = new TextField();
    newLineName.setPromptText("New line name");
    TextField newLineColor = new TextField("#0B5ED7");
    newLineColor.setPromptText("Line color #RRGGBB");
    Label formHint = new Label(
            "A physical station can belong to more than one line. "
                    + "An unassigned station stays off the passenger map until you place it.");
    formHint.setWrapText(true);
    Label formStatus = new Label();
    formStatus.setWrapText(true);

    Runnable loadLineStops = () -> {
        neighborBox.getItems().clear();
        MetroNetworkDAO.LineRow line = lineBox.getValue();
        if (line == null) {
            return;
        }
        try {
            neighborBox.getItems().setAll(new MetroNetworkDAO().listStops(line.lineId()));
        } catch (SQLException error) {
            formStatus.setText("Unable to load stops for the selected line.");
        }
    };
    lineBox.setOnAction(event -> loadLineStops.run());
    try {
        lineBox.getItems().setAll(new MetroNetworkDAO().listLines());
    } catch (SQLException error) {
        formStatus.setText("Metro lines could not be loaded.");
    }

    VBox lineGroup = fieldGroup("Existing line", lineBox);
    VBox placementGroup = fieldGroup("Placement", placementBox);
    VBox neighborGroup = fieldGroup("Neighbour stop", neighborBox);
    VBox travelFromGroup = fieldGroup("Travel time from previous stop (seconds)", travelFromField);
    VBox travelToGroup = fieldGroup("Travel time to the next stop (seconds)", travelToField);
    VBox dwellGroup = fieldGroup("Dwell time at this stop (seconds)", dwellField);
    VBox newCodeGroup = fieldGroup("New line code", newLineCode);
    VBox newNameGroup = fieldGroup("New line name", newLineName);
    VBox newColorGroup = fieldGroup("Line color #RRGGBB", newLineColor);

    Runnable syncAssignment = () -> {
        String choice = assignmentBox.getValue();
        boolean existing = "Add to existing line".equals(choice);
        boolean created = "Create new metro line".equals(choice);
        boolean needsNeighbor = existing && ("After stop".equals(placementBox.getValue())
                || "Before stop".equals(placementBox.getValue()));
        boolean atEnd = existing && "At end".equals(placementBox.getValue());
        boolean atStart = existing && "At beginning".equals(placementBox.getValue());
        boolean afterLast = "After stop".equals(placementBox.getValue())
                && neighborBox.getValue() != null
                && neighborBox.getValue().stopOrder() == neighborBox.getItems().size();
        boolean needsTravelTo = existing && !atEnd && !afterLast
                && !(atStart && neighborBox.getItems().isEmpty());
        setField(lineGroup, existing);
        setField(placementGroup, existing);
        setField(neighborGroup, needsNeighbor);
        setField(travelFromGroup, existing && !atStart);
        setField(travelToGroup, needsTravelTo);
        setField(dwellGroup, existing || created);
        setField(newCodeGroup, created);
        setField(newNameGroup, created);
        setField(newColorGroup, created);
    };
    assignmentBox.setOnAction(event -> syncAssignment.run());
    placementBox.setOnAction(event -> syncAssignment.run());
    neighborBox.setOnAction(event -> syncAssignment.run());
    syncAssignment.run();

    addButton.setOnAction(event -> {
        if (codeField.getText() == null || codeField.getText().isBlank()
                || nameField.getText() == null || nameField.getText().isBlank()) {
            formStatus.setText("Station code and public name are required.");
            return;
        }
        String choice = assignmentBox.getValue();
        String mode = "Create new metro line".equals(choice)
                ? NetworkManagementService.NEW_LINE
                : "Save station as unassigned".equals(choice)
                ? NetworkManagementService.UNASSIGNED
                : NetworkManagementService.EXISTING_LINE;
        String placement = switch (placementBox.getValue() == null ? "" : placementBox.getValue()) {
            case "At beginning" -> "BEGINNING";
            case "After stop" -> "AFTER";
            case "Before stop" -> "BEFORE";
            case "At end" -> "END";
            default -> "";
        };
        int lineId = lineBox.getValue() == null ? 0 : lineBox.getValue().lineId();
        int neighborId = neighborBox.getValue() == null ? 0 : neighborBox.getValue().stationId();
        boolean afterLast = "AFTER".equals(placement)
                && neighborBox.getValue() != null
                && neighborBox.getValue().stopOrder() == neighborBox.getItems().size();
        boolean needsTravelTo = NetworkManagementService.EXISTING_LINE.equals(mode)
                && !"END".equals(placement)
                && !afterLast
                && !("BEGINNING".equals(placement) && neighborBox.getItems().isEmpty());
        int travelFrom = "BEGINNING".equals(placement) ? 0 : parseSeconds(travelFromField.getText());
        int travelTo = needsTravelTo ? parseSeconds(travelToField.getText()) : -1;
        int dwell = parseSeconds(dwellField.getText());
        if (NetworkManagementService.NEW_LINE.equals(mode)) {
            if (newLineCode.getText() == null || newLineCode.getText().isBlank()
                    || newLineName.getText() == null || newLineName.getText().isBlank()) {
                formStatus.setText("A new line needs a unique code and a display name.");
                return;
            }
            if (newLineColor.getText() == null
                    || !newLineColor.getText().trim().matches("#[0-9A-Fa-f]{6}")) {
                formStatus.setText("Line color must look like #RRGGBB.");
                return;
            }
            if (dwell < 0) {
                formStatus.setText("Enter the dwell time at this stop, in whole seconds.");
                return;
            }
        }
        if (NetworkManagementService.EXISTING_LINE.equals(mode)
                && (placement.isBlank() || travelFrom < 0 || dwell < 0
                || (needsTravelTo && travelTo < 0))) {
            formStatus.setText("Choose a placement and enter travel and dwell times in whole seconds.");
            return;
        }
        if (("AFTER".equals(placement) || "BEFORE".equals(placement)) && neighborId <= 0) {
            formStatus.setText("Choose the neighbouring stop on this line.");
            return;
        }
        addButton.setDisable(true);
        try {
            NetworkManagementService.Result result = new NetworkManagementService().addStationToNetwork(
                    codeField.getText(),
                    nameField.getText(),
                    locationField.getText(),
                    mode,
                    lineId,
                    newLineCode.getText(),
                    newLineName.getText(),
                    newLineColor.getText(),
                    placement,
                    neighborId,
                    travelFrom,
                    travelTo,
                    dwell);
            formStatus.setText(result.summary());
            codeField.clear();
            nameField.clear();
            locationField.clear();
            refreshStations.run();
            loadLineStops.run();
        } catch (IllegalArgumentException error) {
            formStatus.setText(error.getMessage());
        } catch (SQLException error) {
            formStatus.setText("The station was not saved. "
                    + (error.getMessage() == null
                    ? "Check the line, stop order and station code."
                    : error.getMessage()));
        } finally {
            addButton.setDisable(false);
        }
    });

    ComboBox<String> statusBox = new ComboBox<>();
    statusBox.getItems().addAll("OPERATIONAL", "CLOSED", "MAINTENANCE");
    table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
        if (selected != null) {
            statusBox.setValue(selected.getStatus());
        }
    });
    statusButton.setOnAction(event -> {
        JourneyDAO.Station selected =
                table.getSelectionModel().getSelectedItem();
        if (selected == null || statusBox.getValue() == null) {
            formStatus.setText("Select a station and a status.");
            return;
        }
        try {
            journeyDAO.updateStationStatus(selected.getStationId(), statusBox.getValue());
            formStatus.setText("Station status updated.");
            refreshStations.run();
        } catch (SQLException e) {
            e.printStackTrace();
            formStatus.setText("Unable to update station status.");
        }
    });

    refreshButton.setOnAction(event ->
            refreshStations.run()
    );

    HBox buttons = new HBox(
            10,
            addButton,
            statusButton,
            refreshButton
    );

    table.setPlaceholder(new Label("No stations in the catalog."));
    table.setMaxHeight(420);
    VBox content = new VBox(
            12,
            title,
            countLabel,
            new Label("Add a station to the network"),
            formHint,
            fieldGroup("Station code", codeField),
            fieldGroup("Public name", nameField),
            fieldGroup("Locality", locationField),
            fieldGroup("Assignment", assignmentBox),
            lineGroup,
            placementGroup,
            neighborGroup,
            travelFromGroup,
            travelToGroup,
            dwellGroup,
            newCodeGroup,
            newNameGroup,
            newColorGroup,
            new Label("Operational status for the selected row"),
            statusBox,
            buttons,
            formStatus,
            table
    );

    content.setPadding(new Insets(20));
    content.setStyle("-fx-background-color: #f8fafc;");

    VBox.setVgrow(
            table,
            javafx.scene.layout.Priority.ALWAYS
    );

    refreshStations.run();
    addButton.getStyleClass().add("primary-button");
    statusButton.getStyleClass().add("ghost-button");
    refreshButton.getStyleClass().add("ghost-button");
    showWorkspace(content, navStations);
}

    // ==========================================
    // 2. MANAGE ROUTES
    // ==========================================

 @FXML
private void handleRoutes() {
    if (!requireAdmin()) {
        return;
    }

    Label title = new Label("Manage Metro Routes");
    title.setStyle(
            "-fx-font-size: 22px;" +
            "-fx-font-weight: bold;"
    );

    // Route input fields
    TextField routeNameField = new TextField();
    routeNameField.setPromptText("Enter route name");

    ComboBox<String> routeTypeBox = new ComboBox<>();
    routeTypeBox.getItems().addAll(
            "SHORTEST",
            "MIN_INTERCHANGE",
            "FASTEST"
    );
    routeTypeBox.setPromptText("Select route type");
    routeTypeBox.setMaxWidth(Double.MAX_VALUE);

    // Route table
    TableView<String[]> table = new TableView<>();
    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );

    TableColumn<String[], String> idCol =
            new TableColumn<>("Route ID");
    idCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[0]
            )
    );

    TableColumn<String[], String> nameCol =
            new TableColumn<>("Route Name");
    nameCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[1]
            )
    );

    TableColumn<String[], String> typeCol =
            new TableColumn<>("Route Type");
    typeCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[2]
            )
    );

    TableColumn<String[], String> statusCol =
            new TableColumn<>("Status");
    statusCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[3]
            )
    );

    TableColumn<String[], String> stationsCol =
            new TableColumn<>("Total Stations");
    stationsCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[4]
            )
    );
    TableColumn<String[], String> kindCol =
            new TableColumn<>("Classification");
    kindCol.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue().length > 5 ? data.getValue()[5] : "Operational"
            )
    );

    table.getColumns().addAll(
            idCol,
            nameCol,
            typeCol,
            statusCol,
            stationsCol,
            kindCol
    );

    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );

    // DAO
    JourneyDAO journeyDAO = new JourneyDAO();

    // Load routes
    Runnable loadRoutes = () -> {
        try {
            table.getItems().setAll(
                    journeyDAO.getAllRoutesForAdmin().stream()
                            .filter(row -> row.length < 6
                                    || !"Passenger itinerary".equals(row[5]))
                            .toList()
            );
        } catch (SQLException ex) {
            showRouteAlert(
                    Alert.AlertType.ERROR,
                    "Database Error",
                    ex.getMessage()
            );
        }
    };

    // Select route to edit
    table.getSelectionModel()
            .selectedItemProperty()
            .addListener((obs, oldValue, selected) -> {
                if (selected != null) {
                    routeNameField.setText(selected[1]);
                    routeTypeBox.setValue(selected[2]);
                }
            });

    // Add Route
    Button addButton = new Button("Add Route");

    addButton.setOnAction(e -> {
        String routeName = routeNameField.getText();
        String routeType = routeTypeBox.getValue();

        if (routeName == null || routeName.isBlank()
                || routeType == null) {

            showRouteAlert(
                    Alert.AlertType.WARNING,
                    "Missing Information",
                    "Enter a route name and select a route type."
            );
            return;
        }

        try {
            int routeId = journeyDAO.addRoute(
                    routeName,
                    routeType
            );

            showRouteAlert(
                    Alert.AlertType.INFORMATION,
                    "Success",
                    "Route created successfully. Route ID: " + routeId
            );

            routeNameField.clear();
            routeTypeBox.getSelectionModel().clearSelection();
            table.getSelectionModel().clearSelection();

            loadRoutes.run();

        } catch (Exception ex) {
            showRouteAlert(
                    Alert.AlertType.ERROR,
                    "Unable to Add Route",
                    ex.getMessage()
            );
        }
    });

    // Edit Route
    Button editButton = new Button("Update Selected");

    editButton.setOnAction(e -> {
        String[] selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showRouteAlert(
                    Alert.AlertType.WARNING,
                    "Select Route",
                    "Please select a route from the table."
            );
            return;
        }

        String routeName = routeNameField.getText();
        String routeType = routeTypeBox.getValue();

        if (routeName == null || routeName.isBlank()
                || routeType == null) {

            showRouteAlert(
                    Alert.AlertType.WARNING,
                    "Missing Information",
                    "Enter a route name and select a route type."
            );
            return;
        }

        try {
            boolean updated = journeyDAO.updateRoute(
                    Integer.parseInt(selected[0]),
                    routeName,
                    routeType
            );

            if (updated) {
                showRouteAlert(
                        Alert.AlertType.INFORMATION,
                        "Success",
                        "Route updated successfully."
                );

                routeNameField.clear();
                routeTypeBox.getSelectionModel().clearSelection();
                table.getSelectionModel().clearSelection();

                loadRoutes.run();

            } else {
                showRouteAlert(
                        Alert.AlertType.WARNING,
                        "Not Updated",
                        "No route was updated."
                );
            }

        } catch (Exception ex) {
            showRouteAlert(
                    Alert.AlertType.ERROR,
                    "Unable to Update Route",
                    ex.getMessage()
            );
        }
    });

    // Deactivate Route
    Button deactivateButton = new Button("Deactivate Route");

    deactivateButton.setOnAction(e -> {
        String[] selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showRouteAlert(
                    Alert.AlertType.WARNING,
                    "Select Route",
                    "Please select a route to deactivate."
            );
            return;
        }

        if ("INACTIVE".equalsIgnoreCase(selected[3])) {
            showRouteAlert(
                    Alert.AlertType.INFORMATION,
                    "Already Inactive",
                    "This route is already inactive."
            );
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Confirm Deactivation");
        confirmation.setHeaderText("Deactivate selected route?");
        confirmation.setContentText(
                "Route: " + selected[1] +
                "\nThe route will no longer be available for new journeys."
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    boolean deactivated =
                            journeyDAO.deactivateRoute(
                                    Integer.parseInt(selected[0])
                            );

                    if (deactivated) {
                        showRouteAlert(
                                Alert.AlertType.INFORMATION,
                                "Success",
                                "Route deactivated successfully."
                        );

                        routeNameField.clear();
                        routeTypeBox.getSelectionModel()
                                .clearSelection();

                        loadRoutes.run();

                    } else {
                        showRouteAlert(
                                Alert.AlertType.WARNING,
                                "Not Deactivated",
                                "The route may already be inactive."
                        );
                    }

                } catch (Exception ex) {
                    showRouteAlert(
                            Alert.AlertType.ERROR,
                            "Unable to Deactivate",
                            ex.getMessage()
                    );
                }
            }
        });
    });

    // Refresh
    Button refreshButton = new Button("Refresh");

    refreshButton.setOnAction(e -> {
        table.getSelectionModel().clearSelection();
        routeNameField.clear();
        routeTypeBox.getSelectionModel().clearSelection();
        loadRoutes.run();
    });

    // Layout
    HBox inputRow = new HBox(
            10,
            routeNameField,
            routeTypeBox
    );

    HBox buttonRow = new HBox(
            10,
            addButton,
            editButton,
            deactivateButton,
            refreshButton
    );

    VBox root = new VBox(
            15,
            title,
            new Label("Route Name and Type"),
            inputRow,
            buttonRow,
            table
    );

    root.setPadding(new Insets(20));

    VBox.setVgrow(table, Priority.ALWAYS);
    showWorkspace(root, navRoutes);
    loadRoutes.run();
}

    // ==========================================
    // 3. VIEW ALL BOOKINGS
    // ==========================================

    @FXML
    private void handleBookings() {
        if (!requireAdmin()) {
            return;
        }
        loadBookingsWindow();
    }

    private void loadBookingsWindow() {

        try {
            TicketDAO ticketDAO = new TicketDAO();

            List<Ticket> tickets =
                    ticketDAO.getAllBookingsForAdmin();

            TableView<Ticket> table = new TableView<>();

            TableColumn<Ticket, Integer> idColumn =
                    new TableColumn<>("Ticket ID");

            idColumn.setCellValueFactory(
                    new PropertyValueFactory<>("ticketId")
            );

            TableColumn<Ticket, String> codeColumn =
                    new TableColumn<>("Ticket Code");

            codeColumn.setCellValueFactory(
                    new PropertyValueFactory<>("ticketCode")
            );

            TableColumn<Ticket, Integer> passengerColumn =
                    new TableColumn<>("Passenger ID");

            passengerColumn.setCellValueFactory(
                    new PropertyValueFactory<>("passengerId")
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

                String date = ticket.getBookedAt() == null
                        ? "N/A"
                        : ticket.getBookedAt().format(
                                DateTimeFormatter.ofPattern(
                                        "dd-MM-yyyy HH:mm"
                                )
                        );

                return new javafx.beans.property.SimpleStringProperty(
                        date
                );
            });

            table.getColumns().addAll(
                    idColumn,
                    codeColumn,
                    passengerColumn,
                    routeColumn,
                    sourceColumn,
                    destinationColumn,
                    fareColumn,
                    statusColumn,
                    dateColumn
            );

            table.setColumnResizePolicy(
                    TableView.CONSTRAINED_RESIZE_POLICY
            );

            Label titleLabel =
                    new Label("All Passenger Bookings");

            titleLabel.setStyle(
                    "-fx-font-size: 24px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-text-fill: #0f766e;"
            );

            Label countLabel = new Label();

            Button refreshButton = new Button("Refresh");

            refreshButton.setOnAction(event -> {

                try {
                    List<Ticket> updatedTickets =
                            ticketDAO.getAllBookingsForAdmin();

                    table.setItems(
                            FXCollections.observableArrayList(
                                    updatedTickets
                            )
                    );

                    countLabel.setText(
                            "Total bookings: " + updatedTickets.size()
                    );

                } catch (SQLException e) {
                    e.printStackTrace();

                    showMessage(
                            "Database Error",
                            "Unable to refresh bookings."
                    );
                }
            });

            countLabel.setText(
                    "Total bookings: " + tickets.size()
            );

            VBox content = new VBox(
                    15,
                    titleLabel,
                    countLabel,
                    refreshButton,
                    table
            );

            content.setPadding(new Insets(20));
            content.setStyle("-fx-background-color: #f8fafc;");

            VBox.setVgrow(
                    table,
                    javafx.scene.layout.Priority.ALWAYS
            );

            showWorkspace(content, navBookings);

        } catch (SQLException e) {
            e.printStackTrace();

            showMessage(
                    "Database Error",
                    "Unable to load bookings. Please try again."
            );
        }
    }


@FXML
private void handleTrains() {
    if (!requireAdmin()) {
        return;
    }

    TrainDAO trainDAO = new TrainDAO();

    Label title = new Label("Manage Metro Trains");
    title.setStyle(
            "-fx-font-size: 24px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #0f766e;"
    );

    // Input fields
    TextField trainNumberField = new TextField();
    trainNumberField.setPromptText("Train Number");

    TextField trainNameField = new TextField();
    trainNameField.setPromptText("Train Name");

    TextField capacityField = new TextField();
    capacityField.setPromptText("Capacity");

    TextField stationIdField = new TextField();
    stationIdField.setPromptText("Current Station ID (optional)");

    ComboBox<String> statusBox = new ComboBox<>();
    statusBox.getItems().addAll(
            "RUNNING",
            "STOPPED",
            "DELAYED",
            "CANCELLED"
    );
    statusBox.setValue("STOPPED");

    // Train table
    TableView<Train> table = new TableView<>();

    TableColumn<Train, Integer> idColumn =
            new TableColumn<>("Train ID");
    idColumn.setCellValueFactory(
            new PropertyValueFactory<>("trainId")
    );

    TableColumn<Train, String> numberColumn =
            new TableColumn<>("Train Number");
    numberColumn.setCellValueFactory(
            new PropertyValueFactory<>("trainNumber")
    );

    TableColumn<Train, String> nameColumn =
            new TableColumn<>("Train Name");
    nameColumn.setCellValueFactory(
            new PropertyValueFactory<>("trainName")
    );

    TableColumn<Train, Integer> capacityColumn =
            new TableColumn<>("Capacity");
    capacityColumn.setCellValueFactory(
            new PropertyValueFactory<>("capacity")
    );

    TableColumn<Train, String> statusColumn =
            new TableColumn<>("Status");
    statusColumn.setCellValueFactory(
            new PropertyValueFactory<>("status")
    );

    TableColumn<Train, Integer> stationColumn =
            new TableColumn<>("Current Station ID");
    stationColumn.setCellValueFactory(
            new PropertyValueFactory<>("currentStationId")
    );

    table.getColumns().addAll(
            idColumn,
            numberColumn,
            nameColumn,
            capacityColumn,
            statusColumn,
            stationColumn
    );

    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );

    Label countLabel = new Label();

    // Refresh train list
    Runnable refreshTrains = () -> {
        try {
            List<Train> trains = trainDAO.getAllTrains();

            table.getItems().setAll(trains);
            countLabel.setText("Total Trains: " + trains.size());

        } catch (SQLException e) {
            e.printStackTrace();
            showMessage("Database Error", e.getMessage());
        }
    };

    // Select train and fill input fields
    table.getSelectionModel()
            .selectedItemProperty()
            .addListener((obs, oldTrain, selectedTrain) -> {

                if (selectedTrain != null) {

                    trainNumberField.setText(
                            selectedTrain.getTrainNumber()
                    );

                    trainNameField.setText(
                            selectedTrain.getTrainName()
                    );

                    capacityField.setText(
                            String.valueOf(selectedTrain.getCapacity())
                    );

                    statusBox.setValue(selectedTrain.getStatus());

                    stationIdField.setText(
                            selectedTrain.getCurrentStationId() == null
                                    ? ""
                                    : selectedTrain.getCurrentStationId().toString()
                    );
                }
            });

    // Add Train
    Button addButton = new Button("Add Train");

    addButton.setOnAction(event -> {

        try {
            String number = trainNumberField.getText().trim();
            String name = trainNameField.getText().trim();
            int capacity = Integer.parseInt(
                    capacityField.getText().trim()
            );

            String status = statusBox.getValue();

            Integer stationId = stationIdField.getText().isBlank()
                    ? null
                    : Integer.parseInt(stationIdField.getText().trim());

            Train train = new Train(
                    number,
                    name,
                    capacity,
                    status,
                    stationId
            );

            int trainId = trainDAO.addTrain(train);

            showMessage(
                    "Success",
                    "Train added successfully. Train ID: " + trainId
            );

            refreshTrains.run();
            trainNumberField.clear();
trainNameField.clear();
capacityField.clear();
stationIdField.clear();
statusBox.setValue("STOPPED");
table.getSelectionModel().clearSelection();

        } catch (NumberFormatException e) {
            showMessage(
                    "Invalid Input",
                    "Enter valid numeric values for capacity and station ID."
            );
        } catch (SQLException | IllegalArgumentException e) {
            showMessage("Unable to Add Train", e.getMessage());
        }
    });

    // Update Train
    Runnable resetTrainForm = () -> {
        trainNumberField.clear();
        trainNameField.clear();
        capacityField.clear();
        stationIdField.clear();
        statusBox.setValue("STOPPED");
        table.getSelectionModel().clearSelection();
    };

    Button updateButton = new Button("Update Train");

    updateButton.setOnAction(event -> {

        Train selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Selection Required", "Select a train first.");
            return;
        }

        try {
            String number = trainNumberField.getText().trim();
            String name = trainNameField.getText().trim();
            int capacity = Integer.parseInt(
                    capacityField.getText().trim()
            );

            String status = statusBox.getValue();

            Integer stationId = stationIdField.getText().isBlank()
                    ? null
                    : Integer.parseInt(stationIdField.getText().trim());

            Train updatedTrain = new Train(
                    selected.getTrainId(),
                    number,
                    name,
                    capacity,
                    status,
                    stationId
            );

            boolean updated = trainDAO.updateTrain(updatedTrain);

            if (updated) {
                showMessage("Success", "Train updated successfully.");
                refreshTrains.run();
                resetTrainForm.run();
            } else {
                showMessage("Not Updated", "No train was updated.");
            }

        } catch (NumberFormatException e) {
            showMessage(
                    "Invalid Input",
                    "Enter valid numeric values for capacity and station ID."
            );
        } catch (SQLException | IllegalArgumentException e) {
            showMessage("Update Error", e.getMessage());
        }
    });

    // Update Status only
    Button statusButton = new Button("Update Status");

    statusButton.setOnAction(event -> {

        Train selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showMessage("Selection Required", "Select a train first.");
            return;
        }

        try {
            boolean updated = trainDAO.updateTrainStatus(
                    selected.getTrainId(),
                    statusBox.getValue()
            );

            if (updated) {
                showMessage("Success", "Train status updated.");
                refreshTrains.run();
            } else {
                showMessage("Not Updated", "Train status was not changed.");
            }

        } catch (SQLException | IllegalArgumentException e) {
            showMessage("Status Error", e.getMessage());
        }
    });

    // Search by train number
    Button searchButton = new Button("Search");

    searchButton.setOnAction(event -> {

        String number = trainNumberField.getText().trim();

        if (number.isEmpty()) {
            showMessage("Search", "Enter a train number.");
            return;
        }

        try {
            Train train = trainDAO.getTrainByNumber(number);

            table.getItems().clear();

            if (train != null) {
                table.getItems().add(train);
                countLabel.setText("Search Result: 1 train");
            } else {
                countLabel.setText("No train found.");
            }

        } catch (SQLException e) {
            showMessage("Search Error", e.getMessage());
        }
    });

    // Refresh
    Button refreshButton = new Button("Refresh");

    refreshButton.setOnAction(event -> {
        resetTrainForm.run();
        refreshTrains.run();
    });

    Button clearButton = new Button("Clear");
    clearButton.setOnAction(event -> resetTrainForm.run());

    HBox inputRow1 = new HBox(
            10,
            trainNumberField,
            trainNameField,
            capacityField
    );

    HBox inputRow2 = new HBox(
            10,
            stationIdField,
            statusBox
    );

    HBox buttonRow = new HBox(
            10,
            addButton,
            updateButton,
            statusButton,
            searchButton,
            refreshButton,
            clearButton
    );

    VBox root = new VBox(
            15,
            title,
            inputRow1,
            inputRow2,
            buttonRow,
            countLabel,
            table
    );

    root.setPadding(new Insets(20));
    root.setStyle("-fx-background-color: #f8fafc;");

    VBox.setVgrow(table, Priority.ALWAYS);
    refreshTrains.run();
    showWorkspace(root, navTrains);
}



    // ==========================================
    // 4. VALIDATE TICKET
    // ==========================================

    @FXML
    private void handleValidateTicket() {
        if (!requireAdmin()) {
            return;
        }
        TextField codeField = new TextField();
        codeField.setPromptText("Ticket code");
        Label result = new Label("Lookup does not mark a ticket USED until Admit is pressed.");
        result.setWrapText(true);
        Button validate = new Button("Validate");
        validate.getStyleClass().add("ghost-button");
        Button admit = new Button("Admit (mark USED)");
        admit.getStyleClass().add("primary-button");
        Button exit = new Button("Record exit");
        exit.getStyleClass().add("ghost-button");
        boolean[] busy = {false};
        validate.setOnAction(event -> {
            String code = codeField.getText();
            if (code == null || code.isBlank()) {
                result.setText("Enter a ticket code.");
                return;
            }
            try {
                Ticket ticket = new TicketDAO().validateTicket(code);
                if (ticket == null) {
                    result.setText("Ticket not found.");
                    return;
                }
                result.setText(
                        "Ticket " + ticket.getTicketCode()
                        + "\nPassenger ID: " + ticket.getPassengerId()
                        + "\n" + ticket.getSourceStation() + " → " + ticket.getDestinationStation()
                        + "\nFare: ₹" + ticket.getFare()
                        + "\nStatus: " + ticket.getTicketStatus()
                        + "\nExpires: " + DateFormats.dateTime(ticket.getExpiresAt())
                        + "\n"
                        + TicketValidityService.validityNote(
                                ticket.getTicketStatus(),
                                ticket.getBookedAt(),
                                ticket.getExpiresAt(),
                                java.time.LocalDateTime.now())
                        + "\nLookup does not consume the ticket.");
            } catch (SQLException error) {
                result.setText("Unable to look up the ticket.");
            }
        });
        javafx.event.EventHandler<javafx.event.ActionEvent> gate = event -> {
            if (busy[0]) {
                return;
            }
            String code = codeField.getText();
            if (code == null || code.isBlank()) {
                result.setText("Enter a ticket code.");
                return;
            }
            boolean entry = event.getSource() == admit;
            busy[0] = true;
            admit.setDisable(true);
            exit.setDisable(true);
            result.setText(entry ? "Checking entry…" : "Checking exit…");
            Task<String> task = new Task<>() {
                @Override
                protected String call() throws Exception {
                    TicketDAO dao = new TicketDAO();
                    java.time.LocalDateTime now = java.time.LocalDateTime.now(DateFormats.ZONE);
                    return entry ? dao.admitAtGate(code.trim(), now) : dao.completeJourney(code.trim(), now);
                }
            };
            task.setOnSucceeded(done -> {
                result.setText(task.getValue());
                busy[0] = false;
                admit.setDisable(false);
                exit.setDisable(false);
            });
            task.setOnFailed(done -> {
                result.setText(entry ? "Unable to admit this ticket." : "Unable to record this exit.");
                busy[0] = false;
                admit.setDisable(false);
                exit.setDisable(false);
            });
            Thread worker = new Thread(task, entry ? "ticket-admit" : "ticket-exit");
            worker.setDaemon(true);
            worker.start();
        };
        admit.setOnAction(gate);
        exit.setOnAction(gate);
        VBox page = new VBox(12,
                new Label("Ticket validation / academic gate"),
                new Label("Admit records entry and starts the journey. Record exit completes it. "
                        + "Validate stays read-only. No physical scanner is connected."),
                codeField, new HBox(10, validate, admit, exit), result);
        page.setPadding(new Insets(20));
        showWorkspace(page, navValidate);
    }

    // ==========================================
    // 5. VIEW STATISTICS
    // ==========================================

    @FXML
    private void handleStatistics() {
        if (!requireAdmin()) {
            return;
        }

        try {
            TicketDAO ticketDAO = new TicketDAO();

            String[] statistics =
                    ticketDAO.getBookingStatistics();

            Label titleLabel =
                    new Label("MetroMind Statistics");

            titleLabel.setStyle(
                    "-fx-font-size: 26px;"
                    + "-fx-font-weight: bold;"
                    + "-fx-text-fill: #0f766e;"
            );

            Label totalLabel =
                    new Label("Total Tickets: " + statistics[0]);

            Label bookedLabel =
                    new Label("Booked Tickets: " + statistics[1]);

            Label usedLabel =
                    new Label("Used Tickets: " + statistics[2]);

            Label cancelledLabel =
                    new Label("Cancelled Tickets: " + statistics[3]);

            Label revenueLabel =
                    new Label("Ticket face value (BOOKED + USED): ₹" + statistics[4]);

            Label expiredLabel =
                    new Label("Expired Tickets: "
                            + (statistics.length > 5 ? statistics[5] : "0"));

            java.math.BigDecimal[] ledger = ticketDAO.refundLedger();
            Label deductionsLabel = new Label(
                    "Fare deductions: " + AdminDisplay.rupees(ledger[0]));
            Label refundsLabel = new Label(
                    "Successful refunds: " + AdminDisplay.rupees(ledger[1]));
            Label chargesLabel = new Label(
                    "Cancellation charges retained: " + AdminDisplay.rupees(ledger[2]));
            Label netLabel = new Label(
                    "Net fare revenue: " + AdminDisplay.rupees(ledger[3]));

            VBox content = new VBox(
                    20,
                    titleLabel,
                    totalLabel,
                    bookedLabel,
                    usedLabel,
                    cancelledLabel,
                    expiredLabel,
                    revenueLabel,
                    deductionsLabel,
                    refundsLabel,
                    chargesLabel,
                    netLabel
            );

            content.setPadding(new Insets(30));

            content.setStyle(
                    "-fx-background-color: #f8fafc;"
            );

            Label fareNote = new Label(
                    "Face value sums BOOKED and USED fares. Net fare revenue is fare deductions minus refund credits. Refunds are not extra revenue. This is not official DMRC revenue.");
            fareNote.setWrapText(true);
            fareNote.getStyleClass().add("disclaimer");
            content.getChildren().add(fareNote);
            showWorkspace(content, navAnalytics);

        } catch (SQLException e) {
            e.printStackTrace();

            showMessage(
                    "Database Error",
                    "Unable to load statistics."
            );
        }
    }

    // ==========================================
    // 6. LOGOUT
    // ==========================================

    @FXML
    private void handleLogout() {
        if (clock != null) {
            clock.stop();
        }
        if (embeddedSimulation != null) {
            embeddedSimulation.shutdown();
            embeddedSimulation = null;
            embeddedSimulationRoot = null;
        }
        MetroMindNavigation.goToLogin(
                sessionUserLabel != null ? sessionUserLabel : welcomeLabel);
    }

    @FXML
    private void handleDashboard() {
        if (!requireAdmin()) {
            return;
        }
        showOverview();
        refreshOverviewAsync();
    }

    @FXML
    private void handleRefreshOverview() {
        if (!requireAdmin()) {
            return;
        }
        refreshOverviewAsync();
    }

    @FXML
    private void handlePlatforms() {
        showNotice("Platforms and facilities",
                "The current schema has no platform or facility tables. "
                        + "This feature is planned for a future version.");
        highlight(navPlatforms);
    }

    @FXML
    private void handlePassengers() {
        if (!requireAdmin()) {
            return;
        }
        try {
            TableView<OperationsDAO.PassengerRow> table = stringTable();
            addCol(table, "Passenger ID", OperationsDAO.PassengerRow::passengerId);
            addCol(table, "User ID", OperationsDAO.PassengerRow::userId);
            addCol(table, "Username", OperationsDAO.PassengerRow::username);
            addCol(table, "Full Name", OperationsDAO.PassengerRow::fullName);
            addCol(table, "Email", OperationsDAO.PassengerRow::email);
            addCol(table, "Phone", OperationsDAO.PassengerRow::phone);
            addCol(table, "Type", OperationsDAO.PassengerRow::passengerType);
            table.setItems(FXCollections.observableArrayList(operationsDAO.listPassengers()));
            table.setPlaceholder(new Label("No passengers registered."));
            showWorkspace(page("Passengers",
                    "user_id and passenger_id are different keys. Password hashes are not shown.",
                    table), navPassengers);
        } catch (SQLException error) {
            showMessage("Passengers", "Unable to load passenger directory.");
        }
    }

    @FXML
    private void handleJourneys() {
        if (!requireAdmin()) {
            return;
        }
        try {
            TableView<OperationsDAO.JourneyRow> table = stringTable();
            addCol(table, "Journey ID", OperationsDAO.JourneyRow::journeyId);
            addCol(table, "Passenger ID", OperationsDAO.JourneyRow::passengerId);
            addCol(table, "Passenger", OperationsDAO.JourneyRow::passengerName);
            addCol(table, "Route", OperationsDAO.JourneyRow::routeName);
            addCol(table, "Source", OperationsDAO.JourneyRow::source);
            addCol(table, "Destination", OperationsDAO.JourneyRow::destination);
            addCol(table, "Status", OperationsDAO.JourneyRow::status);
            table.setItems(FXCollections.observableArrayList(operationsDAO.listJourneys()));
            table.setPlaceholder(new Label("No journeys stored."));
            showWorkspace(page("Journeys",
                    "Read-only directory of planned and historic journeys.",
                    table), navJourneys);
        } catch (SQLException error) {
            showMessage("Journeys", "Unable to load journeys.");
        }
    }

    @FXML
    private void handleMetroCards() {
        if (!requireAdmin()) {
            return;
        }
        try {
            TableView<OperationsDAO.CardRow> table = stringTable();
            addCol(table, "Card ID", OperationsDAO.CardRow::cardId);
            addCol(table, "Number", OperationsDAO.CardRow::maskedNumber);
            addCol(table, "Passenger", OperationsDAO.CardRow::passengerName);
            addCol(table, "Balance", OperationsDAO.CardRow::balance);
            addCol(table, "Status", OperationsDAO.CardRow::status);
            table.setItems(FXCollections.observableArrayList(operationsDAO.listCards()));
            table.setPlaceholder(new Label("No MetroCards issued."));
            showWorkspace(page("MetroCards",
                    "Balances are academic demo values. Card numbers are masked. Eligible cancellations credit 80% to the original MetroCard within 30 minutes.",
                    table), navCards);
        } catch (SQLException error) {
            showMessage("MetroCards", "Unable to load cards.");
        }
    }

    @FXML
    private void handleCrowd() {
        if (!requireAdmin()) {
            return;
        }
        try {
            JourneyDAO journeyDAO = new JourneyDAO();
            ComboBox<JourneyDAO.Station> stationBox = new ComboBox<>();
            stationBox.getItems().setAll(journeyDAO.getAllStationsForAdmin());
            TextField countField = new TextField();
            countField.setPromptText("Observed count (academic)");
            ComboBox<String> levelBox = new ComboBox<>();
            levelBox.getItems().setAll("LOW", "MEDIUM", "HIGH");
            levelBox.setValue("LOW");
            TableView<OperationsDAO.CrowdRow> table = stringTable();
            addCol(table, "ID", OperationsDAO.CrowdRow::crowdId);
            addCol(table, "Station", OperationsDAO.CrowdRow::stationName);
            addCol(table, "Count", OperationsDAO.CrowdRow::passengerCount);
            addCol(table, "Level", OperationsDAO.CrowdRow::crowdLevel);
            addCol(table, "Recorded", OperationsDAO.CrowdRow::recordedAt);
            Runnable refresh = () -> {
                try {
                    table.setItems(FXCollections.observableArrayList(operationsDAO.listCrowd()));
                } catch (SQLException error) {
                    showMessage("Crowd", "Unable to load observations.");
                }
            };
            Button save = new Button("Record observation");
            save.getStyleClass().add("primary-button");
            save.setOnAction(event -> {
                JourneyDAO.Station station = stationBox.getValue();
                if (station == null) {
                    showMessage("Crowd", "Select a station.");
                    return;
                }
                try {
                    operationsDAO.recordCrowd(
                            station.getStationId(),
                            Integer.parseInt(countField.getText().trim()),
                            levelBox.getValue());
                    operationsDAO.recordLog(adminUser.getUserId(), "CROWD",
                            "Recorded crowd at station " + station.getStationId());
                    refresh.run();
                } catch (NumberFormatException error) {
                    showMessage("Crowd", "Count must be a whole number.");
                } catch (SQLException | IllegalArgumentException error) {
                    showMessage("Crowd", error.getMessage());
                }
            });
            refresh.run();
            table.setPlaceholder(new Label("No crowd observations. These are manual academic records, not live sensors."));
            VBox page = page("Crowd monitoring",
                    "Manual academic observations. Not a live passenger-counter feed.",
                    new HBox(10, stationBox, countField, levelBox, save), table);
            showWorkspace(page, navCrowd);
        } catch (SQLException error) {
            showMessage("Crowd", "Unable to open crowd monitoring.");
        }
    }

    @FXML
    private void handleEmergencies() {
        if (!requireAdmin()) {
            return;
        }
        try {
            TextField description = new TextField();
            description.setPromptText("Academic incident description");
            ComboBox<String> level = new ComboBox<>();
            level.getItems().setAll("LOW", "MEDIUM", "HIGH", "CRITICAL");
            level.setValue("LOW");
            TableView<OperationsDAO.EmergencyRow> table = stringTable();
            addCol(table, "ID", OperationsDAO.EmergencyRow::emergencyId);
            addCol(table, "Level", OperationsDAO.EmergencyRow::level);
            addCol(table, "Status", OperationsDAO.EmergencyRow::status);
            addCol(table, "Description", OperationsDAO.EmergencyRow::description);
            Runnable refresh = () -> {
                try {
                    table.setItems(FXCollections.observableArrayList(operationsDAO.listEmergencies()));
                } catch (SQLException error) {
                    showMessage("Emergencies", "Unable to load incidents.");
                }
            };
            Button report = new Button("Report incident");
            report.getStyleClass().add("primary-button");
            report.setOnAction(event -> {
                try {
                    operationsDAO.reportEmergency(
                            null, null, adminUser.getUserId(),
                            level.getValue(), description.getText());
                    operationsDAO.recordLog(adminUser.getUserId(), "EMERGENCY", "Incident reported");
                    refresh.run();
                } catch (SQLException | IllegalArgumentException error) {
                    showMessage("Emergencies", error.getMessage());
                }
            });
            Button resolve = new Button("Mark selected RESOLVED");
            resolve.setOnAction(event -> {
                OperationsDAO.EmergencyRow row = table.getSelectionModel().getSelectedItem();
                if (row == null) {
                    showMessage("Emergencies", "Select an incident.");
                    return;
                }
                try {
                    operationsDAO.updateEmergencyStatus(row.emergencyId(), "RESOLVED");
                    refresh.run();
                } catch (SQLException error) {
                    showMessage("Emergencies", "Unable to update status.");
                }
            });
            refresh.run();
            showWorkspace(page("Emergency management",
                    "Academic incident log. Not a live emergency-dispatch system.",
                    new HBox(10, level, description, report, resolve), table), navEmergencies);
        } catch (RuntimeException error) {
            showMessage("Emergencies", "Unable to open emergencies.");
        }
    }

    @FXML
    private void handleMaintenance() {
        if (!requireAdmin()) {
            return;
        }
        TextField description = new TextField();
        description.setPromptText("Fault or maintenance description");
        TableView<OperationsDAO.MaintenanceRow> table = stringTable();
        addCol(table, "ID", OperationsDAO.MaintenanceRow::maintenanceId);
        addCol(table, "Train ID", OperationsDAO.MaintenanceRow::trainId);
        addCol(table, "Station ID", OperationsDAO.MaintenanceRow::stationId);
        addCol(table, "Status", OperationsDAO.MaintenanceRow::status);
        addCol(table, "Description", OperationsDAO.MaintenanceRow::description);
        Runnable refresh = () -> {
            try {
                table.setItems(FXCollections.observableArrayList(operationsDAO.listMaintenance()));
            } catch (SQLException error) {
                showMessage("Maintenance", "Unable to load records.");
            }
        };
        Button report = new Button("Report fault");
        report.getStyleClass().add("primary-button");
        report.setOnAction(event -> {
            try {
                operationsDAO.reportMaintenance(null, null, description.getText());
                operationsDAO.recordLog(adminUser.getUserId(), "MAINTENANCE", "Fault reported");
                refresh.run();
            } catch (SQLException | IllegalArgumentException error) {
                showMessage("Maintenance", error.getMessage());
            }
        });
        Button complete = new Button("Mark selected COMPLETED");
        complete.setOnAction(event -> {
            OperationsDAO.MaintenanceRow row = table.getSelectionModel().getSelectedItem();
            if (row == null) {
                showMessage("Maintenance", "Select a record.");
                return;
            }
            try {
                operationsDAO.updateMaintenanceStatus(row.maintenanceId(), "COMPLETED");
                refresh.run();
            } catch (SQLException error) {
                showMessage("Maintenance", "Unable to update status.");
            }
        });
        refresh.run();
        showWorkspace(page("Maintenance and faults",
                "Uses schema statuses PENDING, IN_PROGRESS, COMPLETED. Severity is not a schema column.",
                new HBox(10, description, report, complete), table), navMaintenance);
    }

    @FXML
    private void handleLogs() {
        if (!requireAdmin()) {
            return;
        }
        try {
            TableView<OperationsDAO.LogRow> table = stringTable();
            addCol(table, "Log ID", OperationsDAO.LogRow::logId);
            addCol(table, "User", OperationsDAO.LogRow::username);
            addCol(table, "Event", OperationsDAO.LogRow::eventType);
            addCol(table, "Message", OperationsDAO.LogRow::message);
            addCol(table, "Time", OperationsDAO.LogRow::createdAt);
            table.setItems(FXCollections.observableArrayList(operationsDAO.listLogs()));
            table.setPlaceholder(new Label("No system_logs rows yet."));
            showWorkspace(page("Activity logs",
                    "Application events written to system_logs. Passwords are never stored here.",
                    table), navLogs);
        } catch (SQLException error) {
            showMessage("Logs", "Unable to load activity logs.");
        }
    }

    @FXML
    private void handleUsers() {
        if (!requireAdmin()) {
            return;
        }
        try {
            List<OperationsDAO.UserRow> all = operationsDAO.listUsers();
            long admins = all.stream().filter(row -> "ADMIN".equalsIgnoreCase(row.role())).count();
            long passengers = all.stream().filter(row -> "PASSENGER".equalsIgnoreCase(row.role())).count();
            Label summary = new Label(
                    "Total users: " + all.size()
                    + "    Administrators: " + admins
                    + "    Passengers: " + passengers);
            TextField search = new TextField();
            search.setPromptText("Search username or account ID");
            ComboBox<String> roleFilter = new ComboBox<>();
            roleFilter.getItems().addAll("ALL", "ADMIN", "PASSENGER");
            roleFilter.setValue("ALL");
            Button refresh = new Button("Refresh");
            TableView<OperationsDAO.UserRow> table = stringTable();
            addCol(table, "Account ID", row -> DisplayIds.user(row.userId()));
            addCol(table, "Username", OperationsDAO.UserRow::username);
            addCol(table, "Role", OperationsDAO.UserRow::role);
            addCol(table, "Created At", OperationsDAO.UserRow::createdAt);
            table.setPlaceholder(new Label("No accounts match this filter."));
            Label details = new Label("Select an account for details. Password hashes are never shown.");
            details.setWrapText(true);
            UserDAO lookup = new UserDAO();
            Runnable apply = () -> {
                String query = search.getText() == null ? "" : search.getText().trim().toLowerCase();
                Integer parsed = DisplayIds.parse(search.getText());
                String role = roleFilter.getValue();
                table.setItems(FXCollections.observableArrayList(all.stream()
                        .filter(row -> {
                            if (role != null && !"ALL".equals(role)
                                    && !role.equalsIgnoreCase(row.role())) {
                                return false;
                            }
                            if (query.isEmpty()) {
                                return true;
                            }
                            return row.username().toLowerCase().contains(query)
                                    || DisplayIds.user(row.userId()).toLowerCase().contains(query)
                                    || String.valueOf(row.userId()).equals(query)
                                    || (parsed != null && parsed == row.userId());
                        })
                        .toList()));
            };
            table.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, row) -> {
                if (row == null) {
                    details.setText("Select an account for details. Password hashes are never shown.");
                    return;
                }
                if ("ADMIN".equalsIgnoreCase(row.role())) {
                    details.setText("Administrator "
                            + row.username()
                            + "  ·  Account " + DisplayIds.user(row.userId())
                            + "  ·  No passenger profile (expected).");
                    return;
                }
                try {
                    int passengerId = lookup.getPassengerIdByUserId(row.userId());
                    details.setText("Passenger "
                            + row.username()
                            + "  ·  Account " + DisplayIds.user(row.userId())
                            + "  ·  Passenger ID " + DisplayIds.passenger(passengerId)
                            + "  ·  Internal keys stay separate.");
                } catch (SQLException missing) {
                    details.setText("Passenger account "
                            + DisplayIds.user(row.userId())
                            + " has no passenger profile.");
                }
            });
            search.textProperty().addListener((obs, o, n) -> apply.run());
            roleFilter.valueProperty().addListener((obs, o, n) -> apply.run());
            refresh.setOnAction(event -> handleUsers());
            apply.run();
            HBox filters = new HBox(10, search, roleFilter, refresh);
            showWorkspace(page("User Management",
                    "Manage and review registered system accounts. Read-only directory. Extra ADMIN accounts still require bootstrap policy.",
                    summary, filters, table, details), navUsers);
        } catch (SQLException error) {
            showMessage("Users", "Unable to load accounts.");
        }
    }

    @FXML
    private void handleBackup() {
        Label guide = new Label(
                "Use a local database backup tool for the metromind catalog. "
                + "Keep exports outside the repository. This screen does not restore data.");
        guide.setWrapText(true);
        showWorkspace(page("Backup and restore",
                "No automatic restore. Confirmation and a disposable test restore are required before any live restore.",
                guide), navBackup);
    }

    private static <T> TableView<T> stringTable() {
        TableView<T> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    private static <S> void addCol(
            TableView<S> table,
            String title,
            java.util.function.Function<S, ?> getter) {
        TableColumn<S, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(
                data.getValue() == null || getter.apply(data.getValue()) == null
                        ? ""
                        : String.valueOf(getter.apply(data.getValue()))));
        table.getColumns().add(column);
    }

    private static VBox page(String title, String subtitle, javafx.scene.Node... body) {
        Label heading = new Label(title);
        heading.getStyleClass().add("page-title");
        Label sub = new Label(subtitle);
        sub.setWrapText(true);
        sub.getStyleClass().add("page-sub");
        VBox box = new VBox(12);
        box.setPadding(new Insets(20));
        box.getChildren().addAll(heading, sub);
        box.getChildren().addAll(body);
        return box;
    }

    private void showOverview() {
        pauseEmbeddedSimulation();
        if (moduleHost != null) {
            moduleHost.setVisible(false);
            moduleHost.setManaged(false);
            moduleHost.setContent(null);
        }
        if (overviewPane != null) {
            overviewPane.setVisible(true);
            overviewPane.setManaged(true);
        }
        if (noticePane != null) {
            noticePane.setVisible(false);
            noticePane.setManaged(false);
        }
        highlight(navDashboard);
    }

    private static VBox fieldGroup(String caption, javafx.scene.Node field) {
        Label label = new Label(caption);
        VBox group = new VBox(4, label, field);
        return group;
    }

    private static void setField(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private static int parseSeconds(String text) {
        if (text == null || text.isBlank()) {
            return -1;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException error) {
            return -2;
        }
    }

    private void showWorkspace(javafx.scene.Node content, Button nav) {
        pauseEmbeddedSimulation();
        if (overviewPane != null) {
            overviewPane.setVisible(false);
            overviewPane.setManaged(false);
        }
        if (noticePane != null) {
            noticePane.setVisible(false);
            noticePane.setManaged(false);
        }
        if (moduleHost != null) {
            if (content != null) {
                content.getStyleClass().add("workspace-page");
            }
            moduleHost.setContent(content);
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

    private void pauseEmbeddedSimulation() {
        if (embeddedSimulation != null) {
            embeddedSimulation.pauseForNavigation();
        }
    }

    private void showNotice(String title, String body) {
        if (!requireAdmin()) {
            return;
        }
        pauseEmbeddedSimulation();
        if (moduleHost != null) {
            moduleHost.setVisible(false);
            moduleHost.setManaged(false);
        }
        if (overviewPane != null) {
            overviewPane.setVisible(false);
            overviewPane.setManaged(false);
        }
        if (noticePane != null) {
            noticePane.setVisible(true);
            noticePane.setManaged(true);
        }
        if (noticeTitle != null) {
            noticeTitle.setText(title);
        }
        if (noticeBody != null) {
            noticeBody.setText(body);
        }
    }

    private void applyAdminTheme() {
        if (adminRoot == null) {
            return;
        }
        URL css = MetroMindApp.class.getResource("/css/admin.css");
        if (css == null) {
            return;
        }
        String uri = css.toExternalForm();
        if (!adminRoot.getStylesheets().contains(uri)) {
            adminRoot.getStylesheets().add(uri);
        }
    }

    private void startClock() {
        if (clockLabel == null) {
            return;
        }
        DateTimeFormatter format = DateTimeFormatter.ofPattern("EEE d MMM yyyy  HH:mm");
        clockLabel.setText(LocalDateTime.now().format(format));
        clock = new Timeline(new KeyFrame(Duration.seconds(30), event ->
                clockLabel.setText(LocalDateTime.now().format(format))));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
    }

    private void refreshOverviewAsync() {
        if (overviewStatusLabel != null) {
            overviewStatusLabel.setText("Loading database counts…");
            overviewStatusLabel.getStyleClass().setAll("status-ok");
        }
        Task<DashboardOverview> task = new Task<>() {
            @Override
            protected DashboardOverview call() throws Exception {
                return dashboardDAO.loadOverview();
            }
        };
        task.setOnSucceeded(event -> applyOverview(task.getValue()));
        task.setOnFailed(event -> Platform.runLater(() -> {
            if (overviewStatusLabel != null) {
                overviewStatusLabel.setText(
                        "Could not load overview. Check METROMIND_DB_* and MySQL.");
                overviewStatusLabel.getStyleClass().setAll("status-warn");
            }
        }));
        Thread worker = new Thread(task, "admin-overview");
        worker.setDaemon(true);
        worker.start();
    }

    private void applyOverview(DashboardOverview overview) {
        if (overview == null) {
            overview = DashboardOverview.empty();
        }
        setText(kpiStations, String.valueOf(overview.totalStations()));
        setText(kpiStationsNote, overview.operationalStations() + " operational");
        setText(kpiRoutes, String.valueOf(overview.physicalLines()));
        setText(kpiRoutesNote, "Stored route rows: " + overview.totalRoutes()
                + " (includes saved itineraries)");
        setText(kpiTrains, String.valueOf(overview.runningTrains()));
        setText(kpiPassengers, String.valueOf(overview.registeredPassengers()));
        setText(kpiTicketsToday, String.valueOf(overview.ticketsToday()));
        setText(kpiBooked, String.valueOf(overview.bookedTickets()));
        setText(kpiTicketFare, AdminDisplay.rupees(overview.ticketFareTotal()));
        setText(kpiCardFare, AdminDisplay.rupees(overview.cardFareCollected()));
        setText(kpiRecharge, AdminDisplay.rupees(overview.metroCardRechargeTotal()));
        setText(kpiMaintenance, String.valueOf(overview.openMaintenance()));
        setText(kpiEmergencies, String.valueOf(overview.activeEmergencies()));
        if (recentTicketsList != null) {
            recentTicketsList.setItems(FXCollections.observableArrayList(overview.recentTickets()));
        }
        if (trainStatusList != null) {
            trainStatusList.setItems(FXCollections.observableArrayList(overview.trainStatuses()));
        }
        if (overviewStatusLabel != null) {
            overviewStatusLabel.setText("Overview loaded from metromind.");
            overviewStatusLabel.getStyleClass().setAll("status-ok");
        }
    }

    private static void setText(Label label, String value) {
        if (label != null) {
            label.setText(value);
        }
    }

    // ==========================================
    // COMMON MESSAGE
    // ==========================================

    private void showMessage(
            String title,
            String message) {

        Label banner = new Label(title + "\n" + (message == null ? "" : message));
        banner.setWrapText(true);
        banner.getStyleClass().add("status-warn");
        showWorkspace(page(title, message == null ? "" : message, banner), activeNav);
    }
    private void showRouteAlert(Alert.AlertType type, String title, String message) {
    Alert alert = new Alert(type);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(message);
    alert.showAndWait();
}

@FXML
private void handleRouteStations() {
    if (!requireAdmin()) {
        return;
    }

    JourneyDAO journeyDAO = new JourneyDAO();

    ComboBox<String[]> routeComboBox = new ComboBox<>();
    routeComboBox.setPromptText("Select Route");
    routeComboBox.setMaxWidth(Double.MAX_VALUE);

    ComboBox<JourneyDAO.Station> stationComboBox =
            new ComboBox<>();
    stationComboBox.setPromptText("Select Station");
    stationComboBox.setMaxWidth(Double.MAX_VALUE);

    TextField stopOrderField = new TextField();
    stopOrderField.setPromptText("Stop Order (1, 2, 3...)");

    TextField distanceField = new TextField();
    distanceField.setPromptText("Distance from Start");

    TableView<String[]> table = new TableView<>();
    table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY
    );

    TableColumn<String[], String> idColumn =
            new TableColumn<>("Station ID");
    idColumn.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[0]
            )
    );

    TableColumn<String[], String> nameColumn =
            new TableColumn<>("Station Name");
    nameColumn.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[1]
            )
    );

    TableColumn<String[], String> orderColumn =
            new TableColumn<>("Stop Order");
    orderColumn.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[2]
            )
    );

    TableColumn<String[], String> distanceColumn =
            new TableColumn<>("Distance");
    distanceColumn.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                    data.getValue()[3]
            )
    );

    table.getColumns().addAll(
            idColumn,
            nameColumn,
            orderColumn,
            distanceColumn
    );

    Label messageLabel = new Label("Select a route to view stations.");

    Runnable refreshStations = () -> {

        String[] selectedRoute = routeComboBox.getValue();

        if (selectedRoute == null) {
            table.getItems().clear();
            return;
        }

        try {
            table.getItems().setAll(
                    journeyDAO.getStationsByRoute(
                            Integer.parseInt(selectedRoute[0])
                    )
            );

            messageLabel.setText("Route stations loaded.");

        } catch (SQLException ex) {
            ex.printStackTrace();
            messageLabel.setText(
                    "Database Error: " + ex.getMessage()
            );
        }
    };

    routeComboBox.setConverter(
            new javafx.util.StringConverter<>() {

        @Override
        public String toString(String[] route) {
            return route == null
                    ? ""
                    : route[0] + " - " + route[1];
        }

        @Override
        public String[] fromString(String value) {
            return null;
        }
    });

    stationComboBox.setConverter(
            new javafx.util.StringConverter<>() {

        @Override
        public String toString(JourneyDAO.Station station) {
            return station == null
                    ? ""
                    : station.getStationId()
                    + " - "
                    + station.getStationName();
        }

        @Override
        public JourneyDAO.Station fromString(String value) {
            return null;
        }
    });

    try {
        routeComboBox.getItems().setAll(
                journeyDAO.getActiveRoutesForStationManagement()
        );

        stationComboBox.getItems().setAll(
                journeyDAO.getAllStationsForAdmin()
        );

    } catch (SQLException ex) {
        ex.printStackTrace();
        messageLabel.setText(
                "Unable to load routes or stations: " + ex.getMessage()
        );
    }

    routeComboBox.setOnAction(event -> refreshStations.run());

    Button addButton = new Button("Add Station");
    Button removeButton = new Button("Remove Selected");
    Button refreshButton = new Button("Refresh");

    addButton.setOnAction(event -> {

        String[] selectedRoute = routeComboBox.getValue();
        JourneyDAO.Station selectedStation =
                stationComboBox.getValue();

        if (selectedRoute == null || selectedStation == null) {
            messageLabel.setText("Select a route and station.");
            return;
        }

        try {
            int stopOrder = Integer.parseInt(
                    stopOrderField.getText().trim()
            );

            double distance = Double.parseDouble(
                    distanceField.getText().trim()
            );

            if (stopOrder <= 0 || distance < 0) {
                messageLabel.setText(
                        "Stop order must be positive and distance cannot be negative."
                );
                return;
            }

            boolean added = journeyDAO.addStationToRoute(
                    Integer.parseInt(selectedRoute[0]),
                    selectedStation.getStationId(),
                    stopOrder,
                    distance
            );

            if (added) {
                messageLabel.setText("Station added successfully.");

                stopOrderField.clear();
                distanceField.clear();

                refreshStations.run();

            } else {
                messageLabel.setText("Station could not be added.");
            }

        } catch (NumberFormatException ex) {
            messageLabel.setText(
                    "Enter valid stop order and distance."
            );

        } catch (SQLException | IllegalArgumentException ex) {
            ex.printStackTrace();
            messageLabel.setText("Error: " + ex.getMessage());
        }
    });

    removeButton.setOnAction(event -> {

        String[] selectedRoute = routeComboBox.getValue();
        String[] selectedRow =
                table.getSelectionModel().getSelectedItem();

        if (selectedRoute == null || selectedRow == null
                || selectedRow.length == 0) {
            messageLabel.setText(
                    "Select a route and station row first."
            );
            return;
        }

        int routeId;
        int stationId;
        try {
            routeId = Integer.parseInt(selectedRoute[0]);
            stationId = Integer.parseInt(selectedRow[0]);
        } catch (NumberFormatException ex) {
            messageLabel.setText(
                    "The selected route or station id is invalid."
            );
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Remove Route Station");
        confirmation.setHeaderText("Remove this stop from the route?");
        String stationLabel = selectedRow.length > 1
                ? selectedRow[1]
                : selectedRow[0];
        confirmation.setContentText(
                "This removes station "
                        + stationLabel
                        + " from the selected route only. "
                        + "The station stays in the station list."
        );
        if (welcomeLabel != null && welcomeLabel.getScene() != null) {
            confirmation.initOwner(welcomeLabel.getScene().getWindow());
        }

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            messageLabel.setText("Removal cancelled.");
            return;
        }

        try {
            boolean removed = journeyDAO.removeStationFromRoute(
                    routeId, stationId);
            if (removed) {
                messageLabel.setText("Station removed from this route.");
                refreshStations.run();
            } else {
                messageLabel.setText(
                        "That station is not on the selected route."
                );
            }
        } catch (SQLException | IllegalArgumentException ex) {
            messageLabel.setText(ex.getMessage());
        }
    });

    refreshButton.setOnAction(event -> refreshStations.run());

    HBox buttons = new HBox(
            10,
            addButton,
            removeButton,
            refreshButton
    );

    VBox root = new VBox(
            12,
            new Label("Select Route"),
            routeComboBox,
            new Label("Select Station"),
            stationComboBox,
            stopOrderField,
            distanceField,
            buttons,
            messageLabel,
            table
    );

    root.setPadding(new Insets(15));
    root.setStyle("-fx-background-color: #f8fafc;");

    VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

    refreshStations.run();
    showWorkspace(root, navRouteStations);
}



@FXML
private void handleMetroSimulation() {
    if (!requireAdmin()) {
        return;
    }
    try {
        if (embeddedSimulationRoot == null) {
            FXMLLoader loader = new FXMLLoader(
                    MetroMindApp.class.getResource("/fxml/Simulation.fxml")
            );
            embeddedSimulationRoot = loader.load();
            embeddedSimulation = loader.getController();
            URL simCss = MetroMindApp.class.getResource("/css/simulation.css");
            if (simCss != null) {
                embeddedSimulationRoot.getStylesheets().add(simCss.toExternalForm());
            }
        }
        showWorkspace(embeddedSimulationRoot, navSimulation);
    } catch (Exception error) {
        showMessage(
                "Simulation",
                error.getMessage() == null
                        ? "Unable to open the simulation workspace."
                        : error.getMessage()
        );
    }
}

    @FXML
    private void handleTrainMonitor() {
        if (!requireAdmin()) {
            return;
        }
        try {
            TableView<SimulationDAO.TrainLocation> table = stringTable();
            addCol(table, "Train Number", SimulationDAO.TrainLocation::trainNumber);
            addCol(table, "Train Name", SimulationDAO.TrainLocation::trainName);
            addCol(table, "Run Status", SimulationDAO.TrainLocation::status);
            addCol(table, "Last Reached Station", row ->
                    row.lastStation() == null ? "Not reported" : row.lastStation());
            List<SimulationDAO.TrainLocation> rows = new SimulationDAO().listTrainLocations();
            table.setItems(FXCollections.observableArrayList(rows));
            table.setPlaceholder(new Label("No trains have been added to the simulation."));
            Label note = new Label(
                    "Last reached station is trains.current_station_id. "
                    + "It is not GPS. Between-station labels need approved train_runs / movement events.");
            note.setWrapText(true);
            Button openSim = new Button("Open simulation desk");
            openSim.getStyleClass().add("primary-button");
            openSim.setOnAction(event -> handleMetroSimulation());
            showWorkspace(page("Train Movement Monitor",
                    "Simulated train locations for academic demonstration. Not official Delhi Metro live tracking.",
                    note, openSim, table), navTrainMonitor);
        } catch (SQLException error) {
            showMessage("Train Movement Monitor", "Unable to load train locations.");
        }
    }

    @FXML
    private void handleNetworkMap() {
        if (!requireAdmin()) {
            return;
        }
        try {
            MetroMapView map = new MetroMapView();
            map.show(new MetroNetworkDAO().loadGraph());
            Button refresh = new Button("Refresh Network");
            refresh.getStyleClass().add("ghost-button");
            refresh.setOnAction(event -> handleNetworkMap());
            showWorkspace(page("Metro Network Management",
                    "Schematic view of the same graph used for journey planning. Add stations through Stations / Line Stations, then Refresh.",
                    refresh, map), navNetworkMap);
        } catch (SQLException error) {
            showMessage("Metro Network Map", "Unable to load the network graph.");
        }
    }

    @FXML
    private void handleMetroLines() {
        if (!requireAdmin()) {
            return;
        }
        try {
            MetroNetworkDAO dao = new MetroNetworkDAO();
            TableView<MetroNetworkDAO.LineRow> table = stringTable();
            addCol(table, "Code", MetroNetworkDAO.LineRow::lineCode);
            addCol(table, "Line", MetroNetworkDAO.LineRow::lineName);
            addCol(table, "Color", MetroNetworkDAO.LineRow::color);
            addCol(table, "Stations", MetroNetworkDAO.LineRow::stationCount);
            addCol(table, "First", row -> row.firstStation() == null ? "—" : row.firstStation());
            addCol(table, "Last", row -> row.lastStation() == null ? "—" : row.lastStation());
            addCol(table, "Status", MetroNetworkDAO.LineRow::status);
            addCol(table, "Coverage", MetroNetworkDAO.LineRow::coverage);
            table.setItems(FXCollections.observableArrayList(dao.listLines()));
            table.setPlaceholder(new Label("No metro lines seeded. Run DelhiMetroSeed (opt-in)."));
            Label note = new Label(
                    "Partial academic corridors. Not complete DMRC lines. "
                    + "routes.route_type is still a planner preference, not a line colour.");
            note.setWrapText(true);
            TextField code = new TextField();
            code.setPromptText("Line code");
            TextField name = new TextField();
            name.setPromptText("Line name");
            TextField color = new TextField("#10213D");
            color.setPromptText("Display color");
            TextField description = new TextField();
            description.setPromptText("Description");
            Label status = new Label();
            Button save = new Button("Add Line");
            save.getStyleClass().add("primary-button");
            save.setOnAction(event -> {
                try {
                    dao.createLine(code.getText(), name.getText(), color.getText(), description.getText());
                    table.setItems(FXCollections.observableArrayList(dao.listLines()));
                    status.setText("Line saved as DRAFT. Assign stations from Line Stations.");
                } catch (SQLException | IllegalArgumentException error) {
                    status.setText(error.getMessage() == null ? "Unable to save line." : error.getMessage());
                }
            });
            showWorkspace(page("Metro Lines",
                    "Physical lines are independent of journey planner enums.",
                    note, code, name, color, description, save, status, table), navMetroLines);
        } catch (SQLException error) {
            showMessage("Metro Lines",
                    "Line tables are not installed yet. Apply db/migrations/001_metro_lines_and_runs.sql.");
        }
    }

    @FXML
    private void handleLineStations() {
        if (!requireAdmin()) {
            return;
        }
        try {
            MetroNetworkDAO dao = new MetroNetworkDAO();
            ComboBox<MetroNetworkDAO.LineRow> lines = new ComboBox<>();
            lines.getItems().addAll(dao.listLines());
            LineSelectors.decorate(lines);
            lines.setMaxWidth(Double.MAX_VALUE);
            TableView<LineStop> table = stringTable();
            addCol(table, "Stop", LineStop::stopOrder);
            addCol(table, "Code", LineStop::stationCode);
            addCol(table, "Station", LineStop::stationName);
            addCol(table, "Travel s", LineStop::travelSecondsFromPrevious);
            addCol(table, "Dwell s", LineStop::dwellSeconds);
            addCol(table, "Station status", LineStop::stationStatus);
            addCol(table, "Stop status", LineStop::stopStatus);
            Label interchange = new Label();
            interchange.setWrapText(true);
            lines.valueProperty().addListener((obs, old, line) -> {
                if (line == null) {
                    return;
                }
                try {
                    table.setItems(FXCollections.observableArrayList(dao.listStops(line.lineId())));
                } catch (SQLException error) {
                    showMessage("Line Stations", "Unable to load stops.");
                }
            });
            ComboBox<JourneyDAO.Station> stations = new ComboBox<>();
            stations.getItems().addAll(new JourneyDAO().getAllStations());
            stations.setPromptText("Existing station");
            TextField travel = new TextField();
            travel.setPromptText("Travel time from previous stop (seconds)");
            TextField dwell = new TextField();
            dwell.setPromptText("Dwell time (seconds)");
            Label status = new Label();
            Button addStop = new Button("Add at end");
            addStop.getStyleClass().add("primary-button");
            addStop.setOnAction(event -> {
                MetroNetworkDAO.LineRow line = lines.getValue();
                JourneyDAO.Station station = stations.getValue();
                if (line == null || station == null) {
                    status.setText("Select a line and an existing station.");
                    return;
                }
                try {
                    dao.appendStop(
                            line.lineId(),
                            station.getStationId(),
                            Integer.parseInt(travel.getText().trim()),
                            Integer.parseInt(dwell.getText().trim()));
                    table.setItems(FXCollections.observableArrayList(dao.listStops(line.lineId())));
                    status.setText("Stop appended at the end. Use Stations to insert before or after an existing stop.");
                } catch (Exception error) {
                    status.setText(error.getMessage() == null ? "Unable to add stop." : error.getMessage());
                }
            });
            if (!lines.getItems().isEmpty()) {
                lines.getSelectionModel().selectFirst();
            }
            showWorkspace(page("Line Stations",
                    "Ordered physical stops. This screen appends at the end. "
                            + "Use Stations to insert a stop at the beginning, before, or after another stop. "
                            + "Botanical Garden remains one station on both sample lines.",
                    lines,
                    interchange,
                    new Label("Existing station"),
                    stations,
                    new Label("Travel time from previous stop (seconds)"),
                    travel,
                    new Label("Dwell time (seconds)"),
                    dwell,
                    addStop,
                    status,
                    table), navLineStations);
        } catch (SQLException error) {
            showMessage("Line Stations", "Unable to load metro lines.");
        }
    }

    @FXML
    private void handleInterchanges() {
        if (!requireAdmin()) {
            return;
        }
        try {
            List<String> rows = new ArrayList<>();
            for (MetroNetworkDAO.LineRow line : new MetroNetworkDAO().listLines()) {
                for (LineStop stop : new MetroNetworkDAO().listStops(line.lineId())) {
                    List<String> membership = new MetroNetworkDAO().linesForStation(stop.stationId());
                    if (membership.size() > 1) {
                        String text = stop.stationName() + " · " + String.join(" / ", membership);
                        if (!rows.contains(text)) {
                            rows.add(text);
                        }
                    }
                }
            }
            ListView<String> list = new ListView<>(FXCollections.observableArrayList(rows));
            list.setPlaceholder(new Label("No interchange stations found."));
            showWorkspace(page("Interchanges",
                    "A station has one canonical identity even when it belongs to two lines.",
                    list), navInterchanges);
        } catch (SQLException error) {
            showMessage("Interchanges", "Unable to load interchange data.");
        }
    }

    @FXML
    private void handleTimetables() {
        if (!requireAdmin()) {
            return;
        }
        try {
            MetroNetworkDAO dao = new MetroNetworkDAO();
            ComboBox<MetroNetworkDAO.LineRow> lines = new ComboBox<>();
            lines.getItems().addAll(dao.listLines());
            LineSelectors.decorate(lines);
            ComboBox<String> direction = new ComboBox<>();
            direction.getItems().addAll("Forward", "Reverse");
            direction.setValue("Forward");
            TableView<TimetableGenerator.StopTime> table = stringTable();
            addCol(table, "Stop", TimetableGenerator.StopTime::stopOrder);
            addCol(table, "Station", TimetableGenerator.StopTime::stationName);
            addCol(table, "Arrival", row -> row.arrival() == null ? "—" : row.arrival().toString());
            addCol(table, "Departure", row -> row.departure() == null ? "—" : row.departure().toString());
            Label banner = new Label("DEMO SCHEDULE · SIMULATED ETA · NOT LIVE DMRC DATA");
            banner.getStyleClass().add("status-warn");
            Runnable loadTimes = () -> {
                MetroNetworkDAO.LineRow line = lines.getValue();
                if (line == null) {
                    return;
                }
                try {
                    List<LineStop> stops = dao.listStops(line.lineId());
                    if (stops.size() < 2) {
                        table.setItems(FXCollections.observableArrayList());
                        return;
                    }
                    LocalTime start = "MAGENTA".equals(line.lineCode())
                            ? LocalTime.of(8, 5)
                            : LocalTime.of(8, 0);
                    table.setItems(FXCollections.observableArrayList(
                            new TimetableGenerator().generateFromStops(
                                    stops, start, "Reverse".equals(direction.getValue()))));
                } catch (Exception error) {
                    table.setPlaceholder(new Label(error.getMessage()));
                }
            };
            lines.valueProperty().addListener((obs, old, line) -> loadTimes.run());
            direction.valueProperty().addListener((obs, old, value) -> loadTimes.run());
            if (!lines.getItems().isEmpty()) {
                lines.getSelectionModel().selectFirst();
            }
            showWorkspace(page("Train Timetables",
                    "Generated from configured per-stop travel and dwell seconds. Not official DMRC times.",
                    banner, lines, direction, table), navTimetables);
        } catch (SQLException error) {
            showMessage("Timetables", "Unable to load lines.");
        }
    }
}
