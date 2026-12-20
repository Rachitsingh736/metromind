package com.metromind.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.metromind.util.DBConnection;

public class OperationsDAO {

    public record PassengerRow(
            int passengerId,
            int userId,
            String username,
            String fullName,
            String email,
            String phone,
            String passengerType) {
    }

    public record JourneyRow(
            int journeyId,
            int passengerId,
            String passengerName,
            String routeName,
            String source,
            String destination,
            String status,
            Timestamp startedAt,
            Timestamp completedAt) {
    }

    public record CardRow(
            int cardId,
            String maskedNumber,
            int passengerId,
            String passengerName,
            BigDecimal balance,
            String status,
            Timestamp issuedAt) {
    }

    public record CrowdRow(
            int crowdId,
            int stationId,
            String stationName,
            int passengerCount,
            String crowdLevel,
            Timestamp recordedAt) {
    }

    public record EmergencyRow(
            int emergencyId,
            Integer stationId,
            Integer trainId,
            String level,
            String description,
            String status,
            Timestamp reportedAt,
            Timestamp resolvedAt) {
    }

    public record MaintenanceRow(
            int maintenanceId,
            Integer trainId,
            Integer stationId,
            String description,
            String status,
            Timestamp scheduledAt,
            Timestamp completedAt) {
    }

    public record LogRow(
            long logId,
            Integer userId,
            String username,
            String eventType,
            String message,
            Timestamp createdAt) {
    }

    public record UserRow(int userId, String username, String role, Timestamp createdAt) {
    }

    public List<PassengerRow> listPassengers() throws SQLException {
        String sql = """
                SELECT p.passenger_id, p.user_id, u.username, p.full_name,
                       p.email, p.phone, p.passenger_type
                FROM passengers p
                JOIN users u ON u.user_id = p.user_id
                ORDER BY p.passenger_id
                """;
        List<PassengerRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new PassengerRow(
                        rs.getInt("passenger_id"),
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("passenger_type")));
            }
        }
        return rows;
    }

    public List<JourneyRow> listJourneys() throws SQLException {
        String sql = """
                SELECT j.journey_id, j.passenger_id, p.full_name, r.route_name,
                       src.station_name AS source_name,
                       dest.station_name AS destination_name,
                       j.journey_status, j.started_at, j.completed_at
                FROM journeys j
                JOIN passengers p ON p.passenger_id = j.passenger_id
                LEFT JOIN routes r ON r.route_id = j.route_id
                JOIN stations src ON src.station_id = j.source_station_id
                JOIN stations dest ON dest.station_id = j.destination_station_id
                ORDER BY j.journey_id DESC
                LIMIT 200
                """;
        List<JourneyRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new JourneyRow(
                        rs.getInt("journey_id"),
                        rs.getInt("passenger_id"),
                        rs.getString("full_name"),
                        rs.getString("route_name"),
                        rs.getString("source_name"),
                        rs.getString("destination_name"),
                        rs.getString("journey_status"),
                        rs.getTimestamp("started_at"),
                        rs.getTimestamp("completed_at")));
            }
        }
        return rows;
    }

    public List<CardRow> listCards() throws SQLException {
        String sql = """
                SELECT c.card_id, c.card_number, c.passenger_id, p.full_name,
                       c.balance, c.card_status, c.issued_at
                FROM metro_cards c
                JOIN passengers p ON p.passenger_id = c.passenger_id
                ORDER BY c.card_id DESC
                """;
        List<CardRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new CardRow(
                        rs.getInt("card_id"),
                        mask(rs.getString("card_number")),
                        rs.getInt("passenger_id"),
                        rs.getString("full_name"),
                        rs.getBigDecimal("balance"),
                        rs.getString("card_status"),
                        rs.getTimestamp("issued_at")));
            }
        }
        return rows;
    }

    public List<CrowdRow> listCrowd() throws SQLException {
        String sql = """
                SELECT c.crowd_id, c.station_id, s.station_name, c.passenger_count,
                       c.crowd_level, c.recorded_at
                FROM crowd_status c
                JOIN stations s ON s.station_id = c.station_id
                ORDER BY c.recorded_at DESC
                LIMIT 200
                """;
        return queryCrowd(sql);
    }

    public boolean recordCrowd(int stationId, int count, String level) throws SQLException {
        if (count < 0) {
            throw new IllegalArgumentException("Passenger count cannot be negative.");
        }
        if (!List.of("LOW", "MEDIUM", "HIGH").contains(level)) {
            throw new IllegalArgumentException("Crowd level must be LOW, MEDIUM, or HIGH.");
        }
        String sql = """
                INSERT INTO crowd_status (station_id, passenger_count, crowd_level)
                VALUES (?, ?, ?)
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            ps.setInt(2, count);
            ps.setString(3, level);
            return ps.executeUpdate() == 1;
        }
    }

    public List<EmergencyRow> listEmergencies() throws SQLException {
        String sql = """
                SELECT emergency_id, station_id, train_id, emergency_level,
                       description, emergency_status, reported_at, resolved_at
                FROM emergencies
                ORDER BY reported_at DESC
                LIMIT 200
                """;
        List<EmergencyRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new EmergencyRow(
                        rs.getInt("emergency_id"),
                        (Integer) rs.getObject("station_id"),
                        (Integer) rs.getObject("train_id"),
                        rs.getString("emergency_level"),
                        rs.getString("description"),
                        rs.getString("emergency_status"),
                        rs.getTimestamp("reported_at"),
                        rs.getTimestamp("resolved_at")));
            }
        }
        return rows;
    }

    public boolean reportEmergency(
            Integer stationId,
            Integer trainId,
            Integer reportedBy,
            String level,
            String description) throws SQLException {
        if (!List.of("LOW", "MEDIUM", "HIGH", "CRITICAL").contains(level)) {
            throw new IllegalArgumentException("Invalid emergency level.");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required.");
        }
        String sql = """
                INSERT INTO emergencies
                    (station_id, train_id, reported_by, emergency_level, description)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setNullableInt(ps, 1, stationId);
            setNullableInt(ps, 2, trainId);
            setNullableInt(ps, 3, reportedBy);
            ps.setString(4, level);
            ps.setString(5, description.trim());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean updateEmergencyStatus(int id, String status) throws SQLException {
        if (!List.of("REPORTED", "IN_PROGRESS", "RESOLVED").contains(status)) {
            throw new IllegalArgumentException("Invalid emergency status.");
        }
        String sql = """
                UPDATE emergencies
                SET emergency_status = ?,
                    resolved_at = CASE WHEN ? = 'RESOLVED' THEN CURRENT_TIMESTAMP ELSE resolved_at END
                WHERE emergency_id = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    public List<MaintenanceRow> listMaintenance() throws SQLException {
        String sql = """
                SELECT maintenance_id, train_id, station_id, description,
                       maintenance_status, scheduled_at, completed_at
                FROM maintenance
                ORDER BY maintenance_id DESC
                LIMIT 200
                """;
        List<MaintenanceRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new MaintenanceRow(
                        rs.getInt("maintenance_id"),
                        (Integer) rs.getObject("train_id"),
                        (Integer) rs.getObject("station_id"),
                        rs.getString("description"),
                        rs.getString("maintenance_status"),
                        rs.getTimestamp("scheduled_at"),
                        rs.getTimestamp("completed_at")));
            }
        }
        return rows;
    }

    public boolean reportMaintenance(
            Integer trainId,
            Integer stationId,
            String description) throws SQLException {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required.");
        }
        String sql = """
                INSERT INTO maintenance (train_id, station_id, description, maintenance_status)
                VALUES (?, ?, ?, 'PENDING')
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setNullableInt(ps, 1, trainId);
            setNullableInt(ps, 2, stationId);
            ps.setString(3, description.trim());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean updateMaintenanceStatus(int id, String status) throws SQLException {
        if (!List.of("PENDING", "IN_PROGRESS", "COMPLETED").contains(status)) {
            throw new IllegalArgumentException("Invalid maintenance status.");
        }
        String sql = """
                UPDATE maintenance
                SET maintenance_status = ?,
                    completed_at = CASE WHEN ? = 'COMPLETED' THEN CURRENT_TIMESTAMP ELSE completed_at END
                WHERE maintenance_id = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    public List<LogRow> listLogs() throws SQLException {
        String sql = """
                SELECT l.log_id, l.user_id, u.username, l.event_type, l.message, l.created_at
                FROM system_logs l
                LEFT JOIN users u ON u.user_id = l.user_id
                ORDER BY l.log_id DESC
                LIMIT 300
                """;
        List<LogRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new LogRow(
                        rs.getLong("log_id"),
                        (Integer) rs.getObject("user_id"),
                        rs.getString("username"),
                        rs.getString("event_type"),
                        rs.getString("message"),
                        rs.getTimestamp("created_at")));
            }
        }
        return rows;
    }

    public void recordLog(Integer userId, String eventType, String message) {
        String sql = """
                INSERT INTO system_logs (user_id, event_type, message)
                VALUES (?, ?, ?)
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setNullableInt(ps, 1, userId);
            ps.setString(2, eventType == null ? "EVENT" : eventType);
            ps.setString(3, message == null ? "" : message);
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Audit must not break the primary action.
        }
    }

    public List<UserRow> listUsers() throws SQLException {
        String sql = """
                SELECT user_id, username, role, created_at
                FROM users
                ORDER BY user_id
                """;
        List<UserRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new UserRow(
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getTimestamp("created_at")));
            }
        }
        return rows;
    }

    public static String mask(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return "****";
        }
        return "****" + cardNumber.substring(cardNumber.length() - 4);
    }

    private List<CrowdRow> queryCrowd(String sql) throws SQLException {
        List<CrowdRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new CrowdRow(
                        rs.getInt("crowd_id"),
                        rs.getInt("station_id"),
                        rs.getString("station_name"),
                        rs.getInt("passenger_count"),
                        rs.getString("crowd_level"),
                        rs.getTimestamp("recorded_at")));
            }
        }
        return rows;
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value)
            throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }
}
