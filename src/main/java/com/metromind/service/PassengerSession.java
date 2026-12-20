package com.metromind.service;

import java.sql.SQLException;

import com.metromind.dao.PassengerDAO;
import com.metromind.dao.PassengerDAO.PassengerProfile;

/**
 * Signed-in account id and the separate passenger profile id.
 * Callers that read journeys, tickets, or cards must use {@link #passengerId()}.
 */
public final class PassengerSession {

    private final int userId;
    private final int passengerId;
    private final String username;
    private final String displayName;
    private final String role;

    public PassengerSession(int userId, int passengerId) {
        this(userId, passengerId, null, null, "PASSENGER");
    }

    public PassengerSession(
            int userId,
            int passengerId,
            String username,
            String displayName,
            String role) {
        if (userId <= 0 || passengerId <= 0) {
            throw new IllegalArgumentException(
                    "Account and passenger ids must be positive.");
        }
        this.userId = userId;
        this.passengerId = passengerId;
        this.username = username == null ? "" : username;
        this.displayName = displayName == null || displayName.isBlank()
                ? this.username
                : displayName.trim();
        this.role = role == null ? "PASSENGER" : role;
    }

    public static PassengerSession resolve(int userId, PassengerDAO passengerDAO)
            throws SQLException {
        return resolve(userId, null, "PASSENGER", passengerDAO);
    }

    public static PassengerSession resolve(
            int userId,
            String username,
            String role,
            PassengerDAO passengerDAO) throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        if (passengerDAO == null) {
            throw new IllegalArgumentException("PassengerDAO is required.");
        }

        PassengerProfile profile = passengerDAO.getProfile(userId);
        if (profile == null) {
            throw new SQLException(
                    "Passenger profile not found for this account.");
        }
        if (profile.getUserId() != userId) {
            throw new SQLException(
                    "Passenger profile does not match this account.");
        }
        return new PassengerSession(
                userId,
                profile.getPassengerId(),
                username,
                profile.getFullName(),
                role);
    }

    public int userId() {
        return userId;
    }

    public int passengerId() {
        return passengerId;
    }

    public String username() {
        return username;
    }

    public String displayName() {
        return displayName.isBlank() ? username : displayName;
    }

    public String role() {
        return role;
    }

    public void requireOwns(int recordPassengerId, String record) {
        if (recordPassengerId != passengerId) {
            throw new IllegalArgumentException(
                    "This " + record + " belongs to another passenger.");
        }
    }
}
