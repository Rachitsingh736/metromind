
package com.metromind.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.mindrot.jbcrypt.BCrypt;

import com.metromind.model.User;
import com.metromind.util.DBConnection;

public class UserDAO {

    /**
     * Registers a passenger and creates their passenger profile.
     * Both database inserts succeed or are rolled back together.
     */
    public boolean register(
            String username,
            String password,
            String fullName,
            String email,
            String phone,
            String passengerType) throws SQLException {

        String userSql = """
                INSERT INTO users (username, password_hash, role)
                VALUES (?, ?, 'PASSENGER')
                """;

        String passengerSql = """
                INSERT INTO passengers
                    (user_id, full_name, email, phone, passenger_type)
                VALUES (?, ?, ?, ?, ?)
                """;

        String passwordHash = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int userId;

                // Step 1: Create the user account.
                try (PreparedStatement ps = con.prepareStatement(
                        userSql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, username);
                    ps.setString(2, passwordHash);

                    int affectedRows = ps.executeUpdate();

                    if (affectedRows != 1) {
                        throw new SQLException(
                                "User registration failed.");
                    }

                    try (ResultSet keys = ps.getGeneratedKeys()) {

                        if (!keys.next()) {
                            throw new SQLException(
                                    "Could not retrieve generated user ID.");
                        }

                        userId = keys.getInt(1);
                    }
                }

                // Step 2: Create the associated passenger profile.
                try (PreparedStatement ps =
                        con.prepareStatement(passengerSql)) {

                    ps.setInt(1, userId);
                    ps.setString(2, fullName);

                    if (email == null || email.isBlank()) {
                        ps.setNull(
                                3, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(3, email.trim());
                    }

                    if (phone == null || phone.isBlank()) {
                        ps.setNull(
                                4, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(4, phone.trim());
                    }

                    ps.setString(5, passengerType);

                    int affectedRows = ps.executeUpdate();

                    if (affectedRows != 1) {
                        throw new SQLException(
                                "Passenger profile creation failed.");
                    }
                }

                // Save both records together.
                con.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                try {
                    con.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;

            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /**
     * Authenticates a user by username and password.
     * Returns the User object on success, otherwise null.
     */
    public User login(
            String username,
            String password) throws SQLException {

        String sql = """
                SELECT user_id, username, password_hash, role
                FROM users
                WHERE username = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    String passwordHash =
                            rs.getString("password_hash");

                    if (BCrypt.checkpw(password, passwordHash)) {

                        return new User(
                                rs.getInt("user_id"),
                                rs.getString("username"),
                                null,
                                rs.getString("role")
                        );
                    }
                }
            }
        }

        return null;
    }
    public java.util.Map<String, Object> getPassengerProfile(int userId)
        throws SQLException {

    String sql = """
            SELECT u.user_id, u.username, u.role,
                   p.passenger_id, p.full_name, p.email, p.phone, p.passenger_type
            FROM users u
            LEFT JOIN passengers p ON u.user_id = p.user_id
            WHERE u.user_id = ?
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, userId);

        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                java.util.Map<String, Object> profile =
                        new java.util.LinkedHashMap<>();

                profile.put("user_id", rs.getInt("user_id"));
                profile.put("username", rs.getString("username"));
                profile.put("role", rs.getString("role"));
                int passengerId = rs.getInt("passenger_id");
                profile.put("passenger_id",
                        rs.wasNull() ? null : passengerId);
                profile.put("full_name", rs.getString("full_name"));
                profile.put("email", rs.getString("email"));
                profile.put("phone", rs.getString("phone"));
                profile.put("passenger_type",
                        rs.getString("passenger_type"));

                return profile;
            }
        }
    }

    return null;
}
    /**
     * @deprecated Use {@link #createFirstAdmin(String, String)} for one-time bootstrap.
     */
    @Deprecated
    public boolean createAdmin(String username, String password) throws SQLException {
        return createFirstAdmin(username, password);
    }

    /**
     * One-time first ADMIN insert under a named lock.
     */
    public boolean createFirstAdmin(String username, String password)
            throws SQLException {

        if (username == null || !username.trim()
                .matches("[a-zA-Z0-9_]{3,50}")) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and use only letters, numbers, and underscores.");
        }
        com.metromind.util.PasswordRules.validate(password);

        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt(12));

        try (Connection con = DBConnection.getConnection()) {
            if (!acquireBootstrapLock(con)) {
                throw new SQLException(
                        "Another admin bootstrap is already running.");
            }
            try {
                if (countAdmins(con) > 0) {
                    throw new SQLException(
                            "An ADMIN account already exists.");
                }
                String sql = """
                        INSERT INTO users (username, password_hash, role)
                        VALUES (?, ?, 'ADMIN')
                        """;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, username.trim());
                    ps.setString(2, passwordHash);
                    return ps.executeUpdate() == 1;
                }
            } catch (SQLException error) {
                if (isDuplicateKey(error)) {
                    throw new SQLException("That username is already in use.");
                }
                throw error;
            } finally {
                releaseBootstrapLock(con);
            }
        }
    }

    public int countAdmins() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return countAdmins(con);
        }
    }

    private int countAdmins(Connection con) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN'";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return 0;
    }

    private boolean acquireBootstrapLock(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT GET_LOCK('metromind_admin_bootstrap', 10)")) {
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1;
            }
        }
    }

    private void releaseBootstrapLock(Connection con) {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT RELEASE_LOCK('metromind_admin_bootstrap')")) {
            ps.executeQuery();
        } catch (SQLException ignored) {
            // Lock expires with the connection.
        }
    }

    private boolean isDuplicateKey(SQLException error) {
        return error.getErrorCode() == 1062
                || "23000".equals(error.getSQLState());
    }

public int getPassengerIdByUserId(int userId) throws SQLException {

    String sql = """
            SELECT passenger_id
            FROM passengers
            WHERE user_id = ?
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, userId);

        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("passenger_id");
            }
        }
    }

    throw new SQLException("Passenger profile not found.");
}

}
