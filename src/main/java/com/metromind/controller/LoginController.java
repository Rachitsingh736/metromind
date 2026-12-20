package com.metromind.controller;

import com.metromind.MetroMindApp;
import com.metromind.dao.UserDAO;
import com.metromind.model.User;
import com.metromind.service.AuthService;
import com.metromind.util.DatabaseProbe;
import com.metromind.util.FxmlLoadErrors;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.stage.Stage;
import com.metromind.ui.PasswordReveal;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField visiblePasswordField;
    @FXML
    private ToggleButton togglePasswordButton;
    @FXML
    private Label messageLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Button loginButton;
    @FXML
    private ProgressIndicator busyIndicator;

    private final AuthService authService = new AuthService();
    private final UserDAO userDAO = new UserDAO();
    private boolean submitting;

    @FXML
    private void initialize() {
        DatabaseProbe.Result probe = DatabaseProbe.probe();
        if (statusLabel != null) {
            statusLabel.setText(probe.message());
        }
        if (!probe.ok() && messageLabel != null) {
            messageLabel.setText(probe.message());
        }
        if (passwordField != null && visiblePasswordField != null && togglePasswordButton != null) {
            PasswordReveal.bind(passwordField, visiblePasswordField, togglePasswordButton);
        }
    }

    @FXML
    private void handleLogin() {
        if (submitting) {
            return;
        }
        messageLabel.setText("");
        String username = usernameField.getText();
        String password = PasswordReveal.value(passwordField);
        if (username == null || username.isBlank()) {
            messageLabel.setText("Enter your username.");
            return;
        }
        if (password == null || password.isEmpty()) {
            messageLabel.setText("Enter your password.");
            return;
        }

        submitting = true;
        loginButton.setDisable(true);
        if (busyIndicator != null) {
            busyIndicator.setVisible(true);
        }
        try {
            User user = authService.login(username, password);
            if (user == null) {
                messageLabel.setText("Invalid username or password.");
                return;
            }
            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                try {
                    openDashboard("/fxml/AdminDashboard.fxml", user,
                            "MetroMind - Admin Dashboard");
                } catch (IOException | RuntimeException dashboardError) {
                    FxmlLoadErrors.log(dashboardError);
                    messageLabel.setText(FxmlLoadErrors.userMessage(dashboardError));
                    return;
                }
            } else if ("PASSENGER".equalsIgnoreCase(user.getRole())) {
                try {
                    userDAO.getPassengerIdByUserId(user.getUserId());
                } catch (SQLException missingProfile) {
                    messageLabel.setText("This passenger account is incomplete. Contact an administrator.");
                    return;
                }
                try {
                    openDashboard("/fxml/PassengerDashboard.fxml", user,
                            "MetroMind - Passenger Dashboard");
                } catch (IOException | RuntimeException dashboardError) {
                    FxmlLoadErrors.log(dashboardError);
                    messageLabel.setText(FxmlLoadErrors.userMessage(dashboardError));
                    return;
                }
            } else {
                messageLabel.setText("This account cannot sign in here.");
            }
        } catch (IllegalArgumentException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("Password cannot")) {
                messageLabel.setText("Enter your password.");
            } else if (e.getMessage() != null && e.getMessage().startsWith("Username cannot")) {
                messageLabel.setText("Enter your username.");
            } else if (e.getMessage() != null && e.getMessage().contains("cannot sign in")) {
                messageLabel.setText(e.getMessage());
            } else {
                messageLabel.setText("Invalid username or password.");
            }
        } catch (SQLException e) {
            String detail = e.getMessage();
            if (detail != null && (detail.startsWith("Database configuration")
                    || detail.startsWith("Could not connect")
                    || detail.startsWith("METROMIND_DB_URL"))) {
                messageLabel.setText(detail);
            } else {
                messageLabel.setText("Database error. Please check your connection.");
            }
        } finally {
            submitting = false;
            loginButton.setDisable(false);
            if (busyIndicator != null) {
                busyIndicator.setVisible(false);
            }
        }
    }

    @FXML
    private void handleOpenRegistration() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    MetroMindApp.class.getResource("/fxml/Register.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) usernameField.getScene().getWindow();
            Scene scene = new Scene(root, 1000, 720);
            stage.setScene(scene);
            stage.setTitle("MetroMind - Passenger Registration");
            stage.setMinWidth(800);
            stage.setMinHeight(600);
            stage.centerOnScreen();
        } catch (IOException error) {
            messageLabel.setText("Unable to open registration.");
        }
    }

    private void openDashboard(String fxmlPath, User user, String title) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                FxmlLoadErrors.requireResource(MetroMindApp.class, fxmlPath));
        Parent root = loader.load();
        Object controller = loader.getController();
        if (controller instanceof PassengerDashboardController) {
            ((PassengerDashboardController) controller).setUser(user);
        } else if (controller instanceof AdminDashboardController) {
            ((AdminDashboardController) controller).setUser(user);
        }
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.setScene(new Scene(root, 1280, 800));
        stage.setMinWidth(1040);
        stage.setMinHeight(680);
        stage.setTitle(title);
        stage.centerOnScreen();
    }
}
