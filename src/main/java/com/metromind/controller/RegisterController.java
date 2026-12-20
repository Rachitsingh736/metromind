package com.metromind.controller;

import java.sql.SQLException;

import com.metromind.service.AuthService;
import com.metromind.util.PasswordRules;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class RegisterController {

    @FXML
    private TextField usernameField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField phoneField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmField;
    @FXML
    private TextField passwordVisibleField;
    @FXML
    private TextField confirmVisibleField;
    @FXML
    private ComboBox<String> passengerTypeBox;
    @FXML
    private Button registerButton;
    @FXML
    private Button togglePasswordButton;
    @FXML
    private Label messageLabel;

    private final AuthService authService = new AuthService();
    private boolean showingPassword;

    @FXML
    private void initialize() {
        passengerTypeBox.getItems().setAll("REGULAR", "STUDENT", "SENIOR");
        passengerTypeBox.getSelectionModel().select("REGULAR");
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        confirmVisibleField.textProperty().bindBidirectional(confirmField.textProperty());
    }

    @FXML
    private void handleTogglePassword() {
        showingPassword = !showingPassword;
        passwordField.setVisible(!showingPassword);
        passwordField.setManaged(!showingPassword);
        confirmField.setVisible(!showingPassword);
        confirmField.setManaged(!showingPassword);
        passwordVisibleField.setVisible(showingPassword);
        passwordVisibleField.setManaged(showingPassword);
        confirmVisibleField.setVisible(showingPassword);
        confirmVisibleField.setManaged(showingPassword);
        togglePasswordButton.setText(showingPassword ? "Hide passwords" : "Show passwords");
    }

    @FXML
    private void handleRegister() {
        messageLabel.getStyleClass().setAll("message-error");
        String username = safe(usernameField.getText());
        String fullName = safe(fullNameField.getText());
        String email = safe(emailField.getText());
        String phone = safe(phoneField.getText());
        String password = passwordField.getText();
        String confirm = confirmField.getText();
        String type = passengerTypeBox.getValue();

        if (fullName.isEmpty()) {
            messageLabel.setText("Full name is required.");
            return;
        }
        if (!fullName.matches("(?U)[\\p{L}0-9 .'-]{2,100}")) {
            messageLabel.setText("Enter a reasonable full name.");
            return;
        }
        if (password == null || confirm == null || !password.equals(confirm)) {
            messageLabel.setText("Password and confirmation do not match.");
            return;
        }
        try {
            PasswordRules.validate(password);
        } catch (IllegalArgumentException error) {
            messageLabel.setText(error.getMessage());
            return;
        }

        registerButton.setDisable(true);
        try {
            boolean created = authService.registerPassenger(
                    username, password, fullName, email, phone, type);
            if (created) {
                messageLabel.getStyleClass().setAll("message-ok");
                messageLabel.setText("Account created. Return to login to sign in.");
                passwordField.clear();
                confirmField.clear();
            } else {
                messageLabel.setText("Registration could not be completed.");
            }
        } catch (IllegalArgumentException error) {
            messageLabel.setText(error.getMessage());
        } catch (SQLException error) {
            String detail = error.getMessage();
            if (detail != null && (detail.startsWith("Database configuration")
                    || detail.startsWith("Could not connect")
                    || detail.startsWith("METROMIND_DB_URL"))) {
                messageLabel.setText(detail);
            } else {
                messageLabel.setText("Could not save the account. Please try again.");
            }
        } finally {
            registerButton.setDisable(false);
        }
    }

    @FXML
    private void handleBackToLogin() {
        MetroMindNavigation.goToLogin(registerButton);
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
