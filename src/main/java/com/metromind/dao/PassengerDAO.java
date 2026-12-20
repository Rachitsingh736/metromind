
package com.metromind.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import com.metromind.util.DBConnection;

public class PassengerDAO {

    public static class PassengerProfile {

        private final int passengerId;
        private final int userId;
        private final String fullName;
        private final String email;
        private final String phone;
        private final String passengerType;

        public PassengerProfile(
                int passengerId,
                int userId,
                String fullName,
                String email,
                String phone,
                String passengerType) {

            this.passengerId = passengerId;
            this.userId = userId;
            this.fullName = fullName;
            this.email = email;
            this.phone = phone;
            this.passengerType = passengerType;
        }

        public int getPassengerId() {
            return passengerId;
        }

        public int getUserId() {
            return userId;
        }

        public String getFullName() {
            return fullName;
        }

        public String getEmail() {
            return email;
        }

        public String getPhone() {
            return phone;
        }

        public String getPassengerType() {
            return passengerType;
        }
    }

    public PassengerProfile getProfile(int userId)
            throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be positive.");
        }

        String sql = """
                SELECT passenger_id, user_id, full_name,
                       email, phone, passenger_type
                FROM passengers
                WHERE user_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new PassengerProfile(
                            rs.getInt("passenger_id"),
                            rs.getInt("user_id"),
                            rs.getString("full_name"),
                            rs.getString("email"),
                            rs.getString("phone"),
                            rs.getString("passenger_type")
                    );
                }
            }
        }

        return null;
    }

    public boolean updateProfile(
            int userId,
            String fullName,
            String email,
            String phone) throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "User ID must be positive.");
        }

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "Full name cannot be empty.");
        }

        String sql = """
                UPDATE passengers
                SET full_name = ?,
                    email = ?,
                    phone = ?
                WHERE user_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, fullName.trim());

            if (email == null || email.isBlank()) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, email.trim());
            }

            if (phone == null || phone.isBlank()) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, phone.trim());
            }

            ps.setInt(4, userId);

            return ps.executeUpdate() == 1;
        }
    }
}
