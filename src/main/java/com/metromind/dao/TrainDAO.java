
package com.metromind.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.metromind.model.Train;
import com.metromind.util.DBConnection;

public class TrainDAO {

    private static final String[] VALID_STATUSES = {
            "RUNNING", "STOPPED", "DELAYED", "CANCELLED"
    };

    // 1. Add new train
    public int addTrain(Train train) throws SQLException {

        validateTrain(train);

        String sql = """
                INSERT INTO trains
                (train_number, train_name, capacity, status, current_station_id)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, train.getTrainNumber());
            ps.setString(2, train.getTrainName());
            ps.setInt(3, train.getCapacity());
            ps.setString(4, train.getStatus());

            if (train.getCurrentStationId() == null) {
                ps.setNull(5, java.sql.Types.INTEGER);
            } else {
                ps.setInt(5, train.getCurrentStationId());
            }

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException("Train could not be added.");
    }

    // 2. Get all trains
    public List<Train> getAllTrains() throws SQLException {

        List<Train> trains = new ArrayList<>();

        String sql = """
                SELECT train_id, train_number, train_name,
                       capacity, status, current_station_id
                FROM trains
                ORDER BY train_id DESC
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                trains.add(mapTrain(rs));
            }
        }

        return trains;
    }

    // 3. Search train by ID
    public Train getTrainById(int trainId) throws SQLException {

        String sql = """
                SELECT * FROM trains WHERE train_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, trainId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapTrain(rs);
                }
            }
        }

        return null;
    }

    // 4. Search train by train number
    public Train getTrainByNumber(String trainNumber)
            throws SQLException {

        String sql = """
                SELECT * FROM trains WHERE train_number = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, trainNumber);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapTrain(rs);
                }
            }
        }

        return null;
    }

    // 5. Update train details
    public boolean updateTrain(Train train) throws SQLException {

        validateTrain(train);

        if (train.getTrainId() <= 0) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        String sql = """
                UPDATE trains
                SET train_number = ?,
                    train_name = ?,
                    capacity = ?,
                    status = ?,
                    current_station_id = ?
                WHERE train_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, train.getTrainNumber());
            ps.setString(2, train.getTrainName());
            ps.setInt(3, train.getCapacity());
            ps.setString(4, train.getStatus());

            if (train.getCurrentStationId() == null) {
                ps.setNull(5, java.sql.Types.INTEGER);
            } else {
                ps.setInt(5, train.getCurrentStationId());
            }

            ps.setInt(6, train.getTrainId());

            return ps.executeUpdate() > 0;
        }
    }

    // 6. Update train status
    public boolean updateTrainStatus(int trainId, String status)
            throws SQLException {

        validateStatus(status);

        String sql = """
                UPDATE trains SET status = ? WHERE train_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, trainId);

            return ps.executeUpdate() > 0;
        }
    }

    // 7. Update current station
    public boolean updateCurrentStation(int trainId, Integer stationId)
            throws SQLException {

        String sql = """
                UPDATE trains
                SET current_station_id = ?
                WHERE train_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (stationId == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, stationId);
            }

            ps.setInt(2, trainId);

            return ps.executeUpdate() > 0;
        }
    }

    // 8. Delete train
    public boolean deleteTrain(int trainId) throws SQLException {

        String sql = "DELETE FROM trains WHERE train_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, trainId);

            return ps.executeUpdate() > 0;
        }
    }

    // Map database record to Train object
    private Train mapTrain(ResultSet rs) throws SQLException {

        int stationId = rs.getInt("current_station_id");
        Integer currentStationId = rs.wasNull() ? null : stationId;

        return new Train(
                rs.getInt("train_id"),
                rs.getString("train_number"),
                rs.getString("train_name"),
                rs.getInt("capacity"),
                rs.getString("status"),
                currentStationId
        );
    }

    // Validate train details
    private void validateTrain(Train train) {

        if (train == null) {
            throw new IllegalArgumentException("Train cannot be null.");
        }

        if (train.getTrainNumber() == null
                || train.getTrainNumber().isBlank()) {
            throw new IllegalArgumentException(
                    "Train number is required.");
        }

        if (train.getTrainName() == null
                || train.getTrainName().isBlank()) {
            throw new IllegalArgumentException(
                    "Train name is required.");
        }

        if (train.getCapacity() <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be greater than zero.");
        }

        validateStatus(train.getStatus());
    }

    private void validateStatus(String status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Train status is required.");
        }

        for (String validStatus : VALID_STATUSES) {
            if (validStatus.equals(status)) {
                return;
            }
        }

        throw new IllegalArgumentException(
                "Invalid status. Use RUNNING, STOPPED, DELAYED or CANCELLED.");
    }
}
