
package com.metromind.service;

import java.sql.SQLException;
import java.util.Set;

import com.metromind.dao.UserDAO;
import com.metromind.model.User;

public class AuthService {

    private final UserDAO userDAO;

    public AuthService() {
        this(new UserDAO());
    }

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    /**
     * Registers a passenger and creates their profile.
     */
    public boolean registerPassenger(
            String username,
            String password,
            String fullName,
            String email,
            String phone,
            String passengerType) throws SQLException {

        // Validate username and password.
        validateUsername(username);
        validatePassword(password);

        // Validate full name.
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "Full name cannot be empty.");
        }

        if (fullName.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Full name cannot exceed 100 characters.");
        }

        // Validate email if provided.
        if (email != null && !email.isBlank()
                && !email.trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        // Validate phone number if provided.
        if (phone != null && !phone.isBlank()
                && !phone.trim().matches("[0-9]{10,15}")) {

            throw new IllegalArgumentException(
                    "Phone number must contain 10-15 digits.");
        }

        // Validate passenger type.
        if (passengerType == null
                || !Set.of("REGULAR", "STUDENT", "SENIOR")
                        .contains(passengerType)) {

            throw new IllegalArgumentException(
                    "Invalid passenger type.");
        }

        try {
            return userDAO.register(
                    username.trim(),
                    password,
                    fullName.trim(),
                    email == null || email.isBlank()
                            ? null : email.trim(),
                    phone == null || phone.isBlank()
                            ? null : phone.trim(),
                    passengerType
            );
        } catch (SQLException error) {
            if (error.getErrorCode() == 1062
                    || "23000".equals(error.getSQLState())) {
                throw new IllegalArgumentException(
                        "That username or email is already in use.");
            }
            throw error;
        }
    }

    /**
     * Authenticates a user.
     */
    public User login(
            String username,
            String password) throws SQLException {

        validateUsername(username);

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password cannot be empty.");
        }

        User user = userDAO.login(username.trim(), password);
        if (user == null) {
            return null;
        }
        String role = user.getRole();
        if (role == null) {
            return null;
        }
        if ("ADMIN".equalsIgnoreCase(role) || "PASSENGER".equalsIgnoreCase(role)) {
            return user;
        }
        throw new IllegalArgumentException(
                "This account role cannot sign in to MetroMind.");
    }

    /**
     * Validates the username.
     */
    private void validateUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty.");
        }

        if (!username.trim().matches("[a-zA-Z0-9_]{3,50}")) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and contain "
                    + "only letters, numbers, and underscores.");
        }
    }

    /**
     * Validates the password.
     */
    private void validatePassword(String password) {

        com.metromind.util.PasswordRules.validate(password);
    }
}
