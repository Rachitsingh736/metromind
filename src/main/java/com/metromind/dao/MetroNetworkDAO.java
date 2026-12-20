package com.metromind.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.metromind.network.LineStop;
import com.metromind.network.NetworkGraph;
import com.metromind.util.DBConnection;

public class MetroNetworkDAO {

    public record LineRow(
            int lineId,
            String lineCode,
            String lineName,
            String color,
            String status,
            String coverage,
            int stationCount,
            String firstStation,
            String lastStation) {
    }

    public List<LineRow> listLines() throws SQLException {
        String sql = """
                SELECT l.line_id, l.line_code, l.line_name, l.display_color,
                       l.line_status, l.coverage,
                       COUNT(s.line_station_id) AS station_count,
                       MIN(CASE WHEN s.stop_order = 1 THEN st.station_name END) AS first_station,
                       MAX(CASE WHEN s.stop_order = (
                            SELECT MAX(s2.stop_order) FROM metro_line_stations s2
                            WHERE s2.line_id = l.line_id)
                         THEN st.station_name END) AS last_station
                FROM metro_lines l
                LEFT JOIN metro_line_stations s ON s.line_id = l.line_id
                LEFT JOIN stations st ON st.station_id = s.station_id
                GROUP BY l.line_id, l.line_code, l.line_name, l.display_color,
                         l.line_status, l.coverage
                ORDER BY l.line_name
                """;
        List<LineRow> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new LineRow(
                        rs.getInt("line_id"),
                        rs.getString("line_code"),
                        rs.getString("line_name"),
                        rs.getString("display_color"),
                        rs.getString("line_status"),
                        rs.getString("coverage"),
                        rs.getInt("station_count"),
                        rs.getString("first_station"),
                        rs.getString("last_station")));
            }
        }
        return rows;
    }

    public List<LineStop> listStops(int lineId) throws SQLException {
        String sql = """
                SELECT st.station_id, st.station_name, st.station_code, st.status,
                       s.stop_order, s.travel_seconds_from_previous, s.dwell_seconds,
                       l.line_code, l.line_name, l.display_color, s.stop_status
                FROM metro_line_stations s
                JOIN metro_lines l ON l.line_id = s.line_id
                JOIN stations st ON st.station_id = s.station_id
                WHERE s.line_id = ?
                ORDER BY s.stop_order
                """;
        List<LineStop> stops = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, lineId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    stops.add(mapStop(rs));
                }
            }
        }
        return stops;
    }

    public NetworkGraph loadGraph() throws SQLException {
        String sql = """
                SELECT st.station_id, st.station_name, st.station_code, st.status,
                       s.stop_order, s.travel_seconds_from_previous, s.dwell_seconds,
                       l.line_code, l.line_name, l.display_color, l.line_id, s.stop_status
                FROM metro_line_stations s
                JOIN metro_lines l ON l.line_id = s.line_id
                JOIN stations st ON st.station_id = s.station_id
                WHERE l.line_status = 'ACTIVE'
                ORDER BY l.line_id, s.stop_order
                """;
        Map<String, List<LineStop>> byLine = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LineStop stop = mapStop(rs);
                byLine.computeIfAbsent(stop.lineCode(), key -> new ArrayList<>()).add(stop);
            }
        }
        NetworkGraph graph = new NetworkGraph();
        for (List<LineStop> stops : byLine.values()) {
            graph.connectLine(stops.get(0).lineCode(), stops);
        }
        return graph;
    }

    public List<String> linesForStation(int stationId) throws SQLException {
        String sql = """
                SELECT l.line_name
                FROM metro_line_stations s
                JOIN metro_lines l ON l.line_id = s.line_id
                WHERE s.station_id = ?
                ORDER BY l.line_name
                """;
        List<String> names = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    names.add(rs.getString("line_name"));
                }
            }
        }
        return names;
    }

    public int ensureCompatibilityRoute(
            String routeName,
            String routeType,
            List<Integer> stationIds) throws SQLException {

        if (stationIds == null || stationIds.size() < 2) {
            throw new IllegalArgumentException("A compatibility route needs two stations.");
        }
        String type = routeType == null ? "SHORTEST" : routeType;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Integer existing = findRouteId(con, routeName);
                if (existing != null) {
                    con.commit();
                    return existing;
                }
                int routeId;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO routes (route_name, route_type, active) VALUES (?, ?, 1)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, routeName);
                    ps.setString(2, type);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Route id was not generated.");
                        }
                        routeId = keys.getInt(1);
                    }
                }
                String insertStop = """
                        INSERT INTO route_stations (route_id, station_id, stop_order, distance_from_start)
                        VALUES (?, ?, ?, ?)
                        """;
                try (PreparedStatement ps = con.prepareStatement(insertStop)) {
                    for (int i = 0; i < stationIds.size(); i++) {
                        ps.setInt(1, routeId);
                        ps.setInt(2, stationIds.get(i));
                        ps.setInt(3, i + 1);
                        ps.setDouble(4, i * 1.5);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
                return routeId;
            } catch (SQLException error) {
                con.rollback();
                throw error;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private Integer findRouteId(Connection con, String routeName) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT route_id FROM routes WHERE route_name = ?")) {
            ps.setString(1, routeName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return null;
    }

    private static LineStop mapStop(ResultSet rs) throws SQLException {
        return new LineStop(
                rs.getInt("station_id"),
                rs.getString("station_name"),
                rs.getString("station_code"),
                rs.getString("status"),
                rs.getInt("stop_order"),
                rs.getInt("travel_seconds_from_previous"),
                rs.getInt("dwell_seconds"),
                rs.getString("line_code"),
                rs.getString("line_name"),
                rs.getString("display_color"),
                rs.getString("stop_status"));
    }

    public int createLine(
            String lineCode,
            String lineName,
            String color,
            String description) throws SQLException {

        if (lineCode == null || lineCode.isBlank()
                || lineName == null || lineName.isBlank()) {
            throw new IllegalArgumentException("Line code and name are required.");
        }
        String sql = """
                INSERT INTO metro_lines
                (line_code, line_name, display_color, description, line_status, coverage)
                VALUES (?, ?, ?, ?, 'DRAFT', 'PARTIAL')
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, lineCode.trim().toUpperCase());
            ps.setString(2, lineName.trim());
            ps.setString(3, color == null || color.isBlank() ? "#10213D" : color.trim());
            ps.setString(4, description);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Line id was not generated.");
                }
                return keys.getInt(1);
            }
        }
    }

    public void appendStop(
            int lineId,
            int stationId,
            int travelSeconds,
            int dwellSeconds) throws SQLException {

        String sql = """
                INSERT INTO metro_line_stations
                (line_id, station_id, stop_order, travel_seconds_from_previous, dwell_seconds, stop_status)
                SELECT ?, ?, COALESCE(MAX(stop_order), 0) + 1, ?, ?, 'OPERATIONAL'
                FROM metro_line_stations
                WHERE line_id = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, lineId);
            ps.setInt(2, stationId);
            ps.setInt(3, Math.max(0, travelSeconds));
            ps.setInt(4, Math.max(0, dwellSeconds));
            ps.setInt(5, lineId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The stop could not be added to this line.");
            }
        }
    }
}
