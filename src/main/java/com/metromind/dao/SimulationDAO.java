package com.metromind.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.metromind.simulation.RouteStop;
import com.metromind.simulation.SimulationOption;
import com.metromind.simulation.SimulationSnapshot;
import com.metromind.util.DBConnection;

public class SimulationDAO {

    public List<SimulationOption> listTrains() throws SQLException {
        String sql = """
                SELECT train_id, train_number, train_name, status
                FROM trains
                ORDER BY train_number
                """;
        List<SimulationOption> trains = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                trains.add(new SimulationOption(
                        rs.getInt("train_id"),
                        rs.getString("train_number")
                                + " — "
                                + rs.getString("train_name")
                                + " ("
                                + rs.getString("status")
                                + ")"));
            }
        }
        return trains;
    }

    public List<SimulationOption> listActiveRoutes() throws SQLException {
        String sql = """
                SELECT route_id, route_name
                FROM routes
                WHERE active = 1
                  AND route_name NOT LIKE 'ITN-%'
                ORDER BY route_name
                """;
        List<SimulationOption> routes = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                routes.add(new SimulationOption(
                        rs.getInt("route_id"),
                        rs.getString("route_name")));
            }
        }
        return routes;
    }

    public SimulationSnapshot loadSnapshot(int trainId, int routeId)
            throws SQLException {

        try (Connection con = DBConnection.getConnection()) {
            return loadSnapshot(con, trainId, routeId, false);
        }
    }

    public SimulationSnapshot loadSnapshot(
            Connection con,
            int trainId,
            int routeId,
            boolean lockTrain) throws SQLException {

        String trainSql = lockTrain
                ? """
                    SELECT train_id, train_number, train_name,
                           status, current_station_id
                    FROM trains
                    WHERE train_id = ?
                    FOR UPDATE
                    """
                : """
                    SELECT train_id, train_number, train_name,
                           status, current_station_id
                    FROM trains
                    WHERE train_id = ?
                    """;

        Integer currentStationId = null;
        String trainNumber;
        String trainName;
        String trainStatus;

        try (PreparedStatement ps = con.prepareStatement(trainSql)) {
            ps.setInt(1, trainId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Train not found.");
                }
                trainNumber = rs.getString("train_number");
                trainName = rs.getString("train_name");
                trainStatus = rs.getString("status");
                currentStationId = rs.getObject("current_station_id", Integer.class);
            }
        }

        String routeSql = """
                SELECT route_id, route_name, active
                FROM routes
                WHERE route_id = ?
                """;

        String routeName;
        boolean active;
        try (PreparedStatement ps = con.prepareStatement(routeSql)) {
            ps.setInt(1, routeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Route not found.");
                }
                routeName = rs.getString("route_name");
                active = rs.getInt("active") == 1;
            }
        }

        List<RouteStop> stops = loadStops(con, routeId);
        String currentName = null;
        String previousName = null;
        String nextName = null;
        int step = 0;
        for (int i = 0; i < stops.size(); i++) {
            RouteStop stop = stops.get(i);
            if (currentStationId != null && stop.stationId() == currentStationId) {
                currentName = stop.stationName();
                step = i + 1;
                if (i > 0) {
                    previousName = stops.get(i - 1).stationName();
                }
                for (int j = i + 1; j < stops.size(); j++) {
                    if (stops.get(j).operational()) {
                        nextName = stops.get(j).stationName();
                        break;
                    }
                }
                break;
            }
        }

        return new SimulationSnapshot(
                trainId,
                trainNumber,
                trainName,
                trainStatus,
                routeId,
                routeName,
                active,
                currentStationId,
                currentName,
                previousName,
                nextName,
                step,
                stops.size(),
                stops);
    }

    public void updateTrainLocation(
            Connection con,
            int trainId,
            int stationId,
            String status) throws SQLException {

        String sql = """
                UPDATE trains
                SET current_station_id = ?,
                    status = ?
                WHERE train_id = ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            ps.setString(2, status);
            ps.setInt(3, trainId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Train location could not be updated.");
            }
        }
    }

    public boolean resetDemoTrain(int trainId) throws SQLException {
        String sql = """
                UPDATE trains
                SET current_station_id = NULL,
                    status = 'STOPPED'
                WHERE train_id = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, trainId);
            return ps.executeUpdate() == 1;
        }
    }

    private List<RouteStop> loadStops(Connection con, int routeId)
            throws SQLException {

        String sql = """
                SELECT rs.station_id, s.station_name, rs.stop_order,
                       s.status, rs.distance_from_start
                FROM route_stations rs
                JOIN stations s ON s.station_id = rs.station_id
                WHERE rs.route_id = ?
                ORDER BY rs.stop_order
                """;
        List<RouteStop> stops = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, routeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stops.add(new RouteStop(
                            rs.getInt("station_id"),
                            rs.getString("station_name"),
                            rs.getInt("stop_order"),
                            rs.getString("status"),
                            rs.getDouble("distance_from_start")));
                }
            }
        }
        return stops;
    }

    public record TrainLocation(
            String trainNumber,
            String trainName,
            String status,
            String lastStation) {
    }

    public List<TrainLocation> listTrainLocations() throws SQLException {
        String sql = """
                SELECT t.train_number, t.train_name, t.status, s.station_name
                FROM trains t
                LEFT JOIN stations s ON s.station_id = t.current_station_id
                ORDER BY t.train_number
                """;
        List<TrainLocation> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new TrainLocation(
                        rs.getString("train_number"),
                        rs.getString("train_name"),
                        rs.getString("status"),
                        rs.getString("station_name")));
            }
        }
        return rows;
    }
}
