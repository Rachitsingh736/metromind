package com.metromind.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.metromind.network.StopPlacement;
import com.metromind.util.DBConnection;

/**
 * Adds a physical station and optionally places it on a metro line in one transaction.
 * Unassigned stations are stored but are not drawn as connected map stops.
 */
public final class NetworkManagementService {

    public static final String EXISTING_LINE = "EXISTING_LINE";
    public static final String NEW_LINE = "NEW_LINE";
    public static final String UNASSIGNED = "UNASSIGNED";

    public record Result(int stationId, int lineId, int stopOrder, String summary) {
    }

    public Result addStationToNetwork(
            String code,
            String name,
            String location,
            String assignment,
            int lineId,
            String newLineCode,
            String newLineName,
            String newLineColor,
            String placement,
            int neighborStationId,
            int travelSeconds,
            int travelToNextSeconds,
            int dwellSeconds) throws SQLException {

        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Station code and name are required.");
        }
        String mode = assignment == null ? UNASSIGNED : assignment;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                StoredStation stored = findOrInsertStation(
                        con, code.trim().toUpperCase(), name.trim(), location);
                int stationId = stored.id();
                int resolvedLine = 0;
                int order = 0;
                String summary;
                if (UNASSIGNED.equals(mode)) {
                    summary = "Station saved as unassigned. It will not appear on the active map or in route search until it is added to a line.";
                } else if (NEW_LINE.equals(mode)) {
                    resolvedLine = insertDraftLine(con, newLineCode, newLineName, newLineColor);
                    order = 1;
                    insertStop(con, resolvedLine, stationId, order, 0, dwellSeconds);
                    summary = "Station saved on new DRAFT line "
                            + newLineCode.trim().toUpperCase()
                            + ". Activate the line before passengers can search it.";
                } else if (EXISTING_LINE.equals(mode)) {
                    if (lineId <= 0) {
                        throw new IllegalArgumentException("Choose an existing metro line.");
                    }
                    lockLine(con, lineId);
                    if (alreadyOnLine(con, lineId, stationId)) {
                        throw new IllegalArgumentException(
                                "This station is already a stop on the selected line.");
                    }
                    resolvedLine = lineId;
                    int max = maxOrder(con, lineId);
                    int neighborOrder = neighborStationId <= 0 ? 0 : orderOf(con, lineId, neighborStationId);
                    order = StopPlacement.targetOrder(placement, neighborOrder, max);
                    boolean hasSuccessor = order <= max;
                    if (order > 1 && travelSeconds < 0) {
                        throw new IllegalArgumentException(
                                "Enter the travel time from the previous stop, in seconds.");
                    }
                    if (hasSuccessor && travelToNextSeconds < 0) {
                        throw new IllegalArgumentException(
                                "Enter the travel time to the next stop, in seconds.");
                    }
                    shiftOrders(con, lineId, order);
                    insertStop(con, lineId, stationId, order, travelSeconds, dwellSeconds);
                    if (hasSuccessor) {
                        retimedSuccessor(con, lineId, order + 1, travelToNextSeconds);
                    }
                    summary = "Station added at stop " + order
                            + ". Open Metro Network Map again to see the updated line.";
                } else {
                    throw new IllegalArgumentException("Choose a line assignment.");
                }
                if (stored.reused()) {
                    summary = "Existing station code reused. " + summary;
                }
                bumpVersion(con);
                con.commit();
                return new Result(stationId, resolvedLine, order, summary);
            } catch (SQLException | RuntimeException error) {
                con.rollback();
                throw error;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private record StoredStation(int id, boolean reused) {
    }

    private static StoredStation findOrInsertStation(
            Connection con, String code, String name, String location) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT station_id FROM stations WHERE station_code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new StoredStation(rs.getInt(1), true);
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement(
                """
                INSERT INTO stations (station_code, station_name, location, status)
                VALUES (?, ?, ?, 'OPERATIONAL')
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            if (location == null || location.isBlank()) {
                ps.setNull(3, java.sql.Types.VARCHAR);
            } else {
                ps.setString(3, location.trim());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Station id was not generated.");
                }
                return new StoredStation(keys.getInt(1), false);
            }
        }
    }

    private static int insertDraftLine(
            Connection con, String code, String name, String color) throws SQLException {
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("New line code and name are required.");
        }
        try (PreparedStatement ps = con.prepareStatement(
                """
                INSERT INTO metro_lines
                (line_code, line_name, display_color, line_status, coverage)
                VALUES (?, ?, ?, 'DRAFT', 'PARTIAL')
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code.trim().toUpperCase());
            ps.setString(2, name.trim());
            ps.setString(3, color == null || color.isBlank() ? "#10213D" : color.trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Line id was not generated.");
                }
                return keys.getInt(1);
            }
        }
    }

    private static void lockLine(Connection con, int lineId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT line_id FROM metro_lines WHERE line_id = ? FOR UPDATE")) {
            ps.setInt(1, lineId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("That metro line no longer exists.");
                }
            }
        }
    }

    private static boolean alreadyOnLine(Connection con, int lineId, int stationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM metro_line_stations WHERE line_id = ? AND station_id = ?")) {
            ps.setInt(1, lineId);
            ps.setInt(2, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static int maxOrder(Connection con, int lineId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COALESCE(MAX(stop_order), 0) FROM metro_line_stations WHERE line_id = ? FOR UPDATE")) {
            ps.setInt(1, lineId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static int orderOf(Connection con, int lineId, int stationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT stop_order FROM metro_line_stations WHERE line_id = ? AND station_id = ?")) {
            ps.setInt(1, lineId);
            ps.setInt(2, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("The selected neighbour is not on this line.");
                }
                return rs.getInt(1);
            }
        }
    }

    private static void shiftOrders(Connection con, int lineId, int fromOrder) throws SQLException {
        try (PreparedStatement up = con.prepareStatement(
                """
                UPDATE metro_line_stations
                SET stop_order = stop_order + 1000
                WHERE line_id = ? AND stop_order >= ?
                """);
             PreparedStatement down = con.prepareStatement(
                """
                UPDATE metro_line_stations
                SET stop_order = stop_order - 999
                WHERE line_id = ? AND stop_order >= 1000
                """)) {
            up.setInt(1, lineId);
            up.setInt(2, fromOrder);
            up.executeUpdate();
            down.setInt(1, lineId);
            down.executeUpdate();
        }
    }

    private static void insertStop(
            Connection con,
            int lineId,
            int stationId,
            int order,
            int travelSeconds,
            int dwellSeconds) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                """
                INSERT INTO metro_line_stations
                (line_id, station_id, stop_order, travel_seconds_from_previous, dwell_seconds, stop_status)
                VALUES (?, ?, ?, ?, ?, 'OPERATIONAL')
                """)) {
            ps.setInt(1, lineId);
            ps.setInt(2, stationId);
            ps.setInt(3, order);
            ps.setInt(4, Math.max(0, order == 1 ? 0 : travelSeconds));
            ps.setInt(5, Math.max(0, dwellSeconds));
            ps.executeUpdate();
        }
    }

    private static void retimedSuccessor(
            Connection con, int lineId, int successorOrder, int travelSeconds) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                """
                UPDATE metro_line_stations
                SET travel_seconds_from_previous = ?
                WHERE line_id = ? AND stop_order = ?
                """)) {
            ps.setInt(1, Math.max(0, travelSeconds));
            ps.setInt(2, lineId);
            ps.setInt(3, successorOrder);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The following stop could not be retimed.");
            }
        }
    }

    private static void bumpVersion(Connection con) {
        try (PreparedStatement ps = con.prepareStatement(
                """
                INSERT INTO network_meta (meta_key, meta_value)
                VALUES ('network_version', 1)
                ON DUPLICATE KEY UPDATE meta_value = meta_value + 1
                """)) {
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Version table is optional until migration 004 is applied.
        }
    }
}
