package com.metromind.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.stage.Stage;
import java.sql.SQLException;

import com.metromind.model.Journey;
import com.metromind.util.DBConnection;

public class JourneyDAO {

    // Station data model
    public static class Station {

        private final int stationId;
        private final String stationCode;
        private final String stationName;
        private final String location;
        private final String status;

        public Station(
                int stationId,
                String stationName,
                String location,
                String status) {
            this(stationId, null, stationName, location, status);
        }

        public Station(
                int stationId,
                String stationCode,
                String stationName,
                String location,
                String status) {

            this.stationId = stationId;
            this.stationCode = stationCode;
            this.stationName = stationName;
            this.location = location;
            this.status = status;
        }

        public int getStationId() {
            return stationId;
        }

        public String getStationCode() {
            return stationCode;
        }

        public String getStationName() {
            return stationName;
        }

        public String getLocation() {
            return location;
        }

        public String getStatus() {
            return status;
        }

        @Override
        public String toString() {
            String code = stationCode == null || stationCode.isBlank()
                    ? String.valueOf(stationId)
                    : stationCode;
            return code + " · " + stationName;
        }
    }

    // Fetch all operational stations
    public List<Station> getAllStations() throws SQLException {

        List<Station> stations = new ArrayList<>();

        String sql = """
                SELECT station_id, station_code, station_name, location, status
                FROM stations
                WHERE status = 'OPERATIONAL'
                ORDER BY station_name
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                stations.add(new Station(
                        rs.getInt("station_id"),
                        rs.getString("station_code"),
                        rs.getString("station_name"),
                        rs.getString("location"),
                        rs.getString("status")
                ));
            }
        }

        return stations;
    }
// Fetch all stations for the admin dashboard
public List<Station> getAllStationsForAdmin() throws SQLException {

    List<Station> stations = new ArrayList<>();

    String sql = """
            SELECT station_id, station_code, station_name, location, status
            FROM stations
            ORDER BY station_id
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            stations.add(new Station(
                    rs.getInt("station_id"),
                    rs.getString("station_code"),
                    rs.getString("station_name"),
                    rs.getString("location"),
                    rs.getString("status")
            ));
        }
    }

    return stations;
}


    // Find routes connecting the selected stations
    public List<Journey> findJourneys(
            int sourceStationId,
            int destinationStationId) throws SQLException {

        validateStations(sourceStationId, destinationStationId);

        List<Journey> journeys = new ArrayList<>();

        String sql = """
                SELECT
                    r.route_id,
                    r.route_name,
                    source_station.station_name AS source_name,
                    destination_station.station_name AS destination_name,
                    ABS(destination_rs.distance_from_start
                        - source_rs.distance_from_start) AS distance,
                    ABS(destination_rs.stop_order
                        - source_rs.stop_order) AS number_of_stops
                FROM routes r
                JOIN route_stations source_rs
                    ON r.route_id = source_rs.route_id
                JOIN route_stations destination_rs
                    ON r.route_id = destination_rs.route_id
                JOIN stations source_station
                    ON source_rs.station_id = source_station.station_id
                JOIN stations destination_station
                    ON destination_rs.station_id = destination_station.station_id
                WHERE source_rs.station_id = ?
                  AND destination_rs.station_id = ?
                  AND r.active = 1
                  AND source_rs.stop_order <> destination_rs.stop_order
                  AND source_station.status = 'OPERATIONAL'
                  AND destination_station.status = 'OPERATIONAL'
                ORDER BY distance ASC
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, sourceStationId);
            ps.setInt(2, destinationStationId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Journey journey = new Journey(
                            rs.getInt("route_id"),
                            rs.getString("route_name"),
                            rs.getString("source_name"),
                            rs.getString("destination_name"),
                            rs.getDouble("distance"),
                            rs.getInt("number_of_stops")
                    );

                    journeys.add(journey);
                }
            }
        }

        return journeys;
    }

    // Save a planned journey in the database
    public int createJourney(
            int passengerId,
            int routeId,
            int sourceStationId,
            int destinationStationId) throws SQLException {

        if (passengerId <= 0 || routeId <= 0) {
            throw new IllegalArgumentException(
                    "Passenger ID and route ID must be positive.");
        }

        validateStations(sourceStationId, destinationStationId);

        String sql = """
                INSERT INTO journeys
                (
                    passenger_id,
                    route_id,
                    source_station_id,
                    destination_station_id,
                    journey_status
                )
                VALUES (?, ?, ?, ?, 'PLANNED')
                """;

        try (Connection con = DBConnection.getConnection()) {

            // Confirm that this route connects both selected stations.
            String routeSql = """
                    SELECT COUNT(*)
                    FROM routes r
                    JOIN route_stations source_rs
                        ON r.route_id = source_rs.route_id
                    JOIN route_stations destination_rs
                        ON r.route_id = destination_rs.route_id
                    JOIN stations source_station
                        ON source_station.station_id = source_rs.station_id
                    JOIN stations destination_station
                        ON destination_station.station_id =
                           destination_rs.station_id
                    WHERE r.route_id = ?
                      AND r.active = 1
                      AND source_rs.station_id = ?
                      AND destination_rs.station_id = ?
                      AND source_rs.stop_order <> destination_rs.stop_order
                      AND source_station.status = 'OPERATIONAL'
                      AND destination_station.status = 'OPERATIONAL'
                    """;

            try (PreparedStatement check =
                         con.prepareStatement(routeSql)) {

                check.setInt(1, routeId);
                check.setInt(2, sourceStationId);
                check.setInt(3, destinationStationId);

                try (ResultSet rs = check.executeQuery()) {

                    if (!rs.next() || rs.getInt(1) == 0) {
                        throw new IllegalArgumentException(
                                "Selected route does not connect these stations.");
                    }
                }
            }

            // Save journey
            try (PreparedStatement ps = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt(1, passengerId);
                ps.setInt(2, routeId);
                ps.setInt(3, sourceStationId);
                ps.setInt(4, destinationStationId);

                int rows = ps.executeUpdate();

                if (rows != 1) {
                    throw new SQLException(
                            "Journey could not be saved.");
                }

                try (ResultSet keys = ps.getGeneratedKeys()) {

                    if (keys.next()) {
                        return keys.getInt(1);
                    }

                    throw new SQLException(
                            "Journey ID was not generated.");
                }
            }
        }
    }

    // Validate source and destination
    private void validateStations(
            int sourceStationId,
            int destinationStationId) {

        if (sourceStationId <= 0 || destinationStationId <= 0) {
            throw new IllegalArgumentException(
                    "Station IDs must be positive.");
        }

        if (sourceStationId == destinationStationId) {
            throw new IllegalArgumentException(
                    "Source and destination must be different.");
        }
    }
public int createPlannedJourney(
        int passengerId,
        int routeId,
        int sourceStationId,
        int destinationStationId) throws SQLException {

    String sql = "INSERT INTO journeys "
            + "(passenger_id, route_id, source_station_id, "
            + "destination_station_id, journey_status) "
            + "VALUES (?, ?, ?, ?, 'PLANNED')";

    try (java.sql.Connection conn =
                 DBConnection.getConnection();
         java.sql.PreparedStatement stmt =
                 conn.prepareStatement(
                         sql,
                         java.sql.Statement.RETURN_GENERATED_KEYS)) {

        stmt.setInt(1, passengerId);
        stmt.setInt(2, routeId);
        stmt.setInt(3, sourceStationId);
        stmt.setInt(4, destinationStationId);

        int affectedRows = stmt.executeUpdate();

        if (affectedRows == 0) {
            throw new SQLException("Creating journey failed.");
        }

        try (java.sql.ResultSet keys = stmt.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
    }

    throw new SQLException("Journey ID was not generated.");
}

// Add a new station (Admin)
public boolean addStation(
        String stationCode,
        String stationName,
        String location) throws SQLException {

    if (stationCode == null || stationCode.trim().isEmpty()
            || stationName == null || stationName.trim().isEmpty()) {
        throw new IllegalArgumentException(
                "Station code and station name are required.");
    }

    String sql = """
            INSERT INTO stations (station_code, station_name, location, status)
            VALUES (?, ?, ?, 'OPERATIONAL')
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, stationCode.trim().toUpperCase());
        ps.setString(2, stationName.trim());

        if (location == null || location.trim().isEmpty()) {
            ps.setNull(3, java.sql.Types.VARCHAR);
        } else {
            ps.setString(3, location.trim());
        }

        return ps.executeUpdate() == 1;
    }
}

// Update station status (Admin)
public boolean updateStationStatus(
        int stationId,
        String newStatus) throws SQLException {

    if (stationId <= 0) {
        throw new IllegalArgumentException(
                "Station ID must be positive.");
    }

    if (newStatus == null
            || !java.util.Set.of(
                    "OPERATIONAL", "CLOSED", "MAINTENANCE")
                    .contains(newStatus)) {

        throw new IllegalArgumentException(
                "Invalid status. Use OPERATIONAL, CLOSED, or MAINTENANCE.");
    }

    String sql = """
            UPDATE stations
            SET status = ?
            WHERE station_id = ?
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, newStatus);
        ps.setInt(2, stationId);

        return ps.executeUpdate() == 1;
    }
}

// Get all routes for the admin dashboard
public List<String[]> getAllRoutesForAdmin() throws SQLException {

    List<String[]> routes = new ArrayList<>();

    String sql = """
            SELECT
                r.route_id,
                r.route_name,
                r.route_type,
                r.active,
                COUNT(rs.station_id) AS total_stations
            FROM routes r
            LEFT JOIN route_stations rs
                ON r.route_id = rs.route_id
            GROUP BY
                r.route_id,
                r.route_name,
                r.route_type,
                r.active
            ORDER BY CASE WHEN r.route_name LIKE 'ITN-%' THEN 1 ELSE 0 END, r.route_id
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            String name = rs.getString("route_name");
            routes.add(new String[]{
                    String.valueOf(rs.getInt("route_id")),
                    name,
                    rs.getString("route_type"),
                    rs.getInt("active") == 1 ? "ACTIVE" : "INACTIVE",
                    String.valueOf(rs.getInt("total_stations")),
                    name != null && name.startsWith("ITN-")
                            ? "Passenger itinerary"
                            : "Operational"
            });
        }
    }

    return routes;
}
public List<Journey> getPlannedJourneysByPassenger(int passengerId)
        throws SQLException {

    List<Journey> journeys = new ArrayList<>();

    String sql = """
            SELECT
                j.journey_id,
                j.passenger_id,
                j.route_id,
                r.route_name,
                src.station_name AS source_name,
                dest.station_name AS destination_name,
                ABS(dest_rs.distance_from_start
                    - src_rs.distance_from_start) AS distance,
                ABS(dest_rs.stop_order
                    - src_rs.stop_order) AS number_of_stops
            FROM journeys j
            JOIN routes r
                ON j.route_id = r.route_id
            JOIN stations src
                ON j.source_station_id = src.station_id
            JOIN stations dest
                ON j.destination_station_id = dest.station_id
            JOIN route_stations src_rs
                ON src_rs.route_id = j.route_id
                AND src_rs.station_id = j.source_station_id
            JOIN route_stations dest_rs
                ON dest_rs.route_id = j.route_id
                AND dest_rs.station_id = j.destination_station_id
            WHERE j.passenger_id = ?
              AND j.journey_status = 'PLANNED'
              AND r.active = 1
              AND NOT EXISTS (
                    SELECT 1 FROM tickets t
                    WHERE t.journey_id = j.journey_id
              )
            ORDER BY j.journey_id DESC
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, passengerId);

        try (ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                journeys.add(new Journey(
                        rs.getInt("journey_id"),
                        rs.getInt("passenger_id"),
                        rs.getInt("route_id"),
                        rs.getString("route_name"),
                        rs.getString("source_name"),
                        rs.getString("destination_name"),
                        rs.getDouble("distance"),
                        rs.getInt("number_of_stops")
                ));
            }
        }
    }

    return journeys;
}

public record JourneyHistoryRow(
        int journeyId,
        String source,
        String destination,
        String routeName,
        String status,
        java.sql.Timestamp startedAt,
        java.sql.Timestamp completedAt) {
}

public List<JourneyHistoryRow> getJourneyHistoryByPassenger(int passengerId)
        throws SQLException {
    List<JourneyHistoryRow> rows = new ArrayList<>();
    String sql = """
            SELECT j.journey_id, src.station_name AS source_name,
                   dest.station_name AS destination_name,
                   r.route_name, j.journey_status, j.started_at, j.completed_at
            FROM journeys j
            JOIN stations src ON j.source_station_id = src.station_id
            JOIN stations dest ON j.destination_station_id = dest.station_id
            LEFT JOIN routes r ON j.route_id = r.route_id
            WHERE j.passenger_id = ?
            ORDER BY j.journey_id DESC
            """;
    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setInt(1, passengerId);
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new JourneyHistoryRow(
                        rs.getInt("journey_id"),
                        rs.getString("source_name"),
                        rs.getString("destination_name"),
                        rs.getString("route_name"),
                        rs.getString("journey_status"),
                        rs.getTimestamp("started_at"),
                        rs.getTimestamp("completed_at")));
            }
        }
    }
    return rows;
}

public record JourneyDetail(
        int journeyId,
        String status,
        java.time.LocalDateTime startedAt,
        java.time.LocalDateTime completedAt,
        String ticketCode,
        String ticketStatus,
        List<String> stops) {
}

/**
 * Stop sequence and ticket for one journey owned by this passenger.
 * Returns null when the journey belongs to someone else or does not exist.
 */
public JourneyDetail journeyDetail(int passengerId, int journeyId) throws SQLException {
    if (passengerId <= 0 || journeyId <= 0) {
        return null;
    }
    String head = """
            SELECT j.journey_status, j.started_at, j.completed_at,
                   t.ticket_code, t.ticket_status
            FROM journeys j
            LEFT JOIN tickets t ON t.journey_id = j.journey_id
            WHERE j.journey_id = ? AND j.passenger_id = ?
            """;
    String stops = """
            SELECT rs.stop_order, st.station_name,
                   GROUP_CONCAT(DISTINCT ml.line_name ORDER BY ml.line_name SEPARATOR ' / ') AS line_names
            FROM journeys j
            JOIN route_stations rs ON rs.route_id = j.route_id
            JOIN stations st ON st.station_id = rs.station_id
            LEFT JOIN metro_line_stations mls ON mls.station_id = st.station_id
            LEFT JOIN metro_lines ml ON ml.line_id = mls.line_id AND ml.line_status = 'ACTIVE'
            WHERE j.journey_id = ? AND j.passenger_id = ?
            GROUP BY rs.stop_order, st.station_name
            ORDER BY rs.stop_order
            """;
    try (Connection con = DBConnection.getConnection();
         PreparedStatement header = con.prepareStatement(head);
         PreparedStatement sequence = con.prepareStatement(stops)) {
        header.setInt(1, journeyId);
        header.setInt(2, passengerId);
        String status;
        java.sql.Timestamp started;
        java.sql.Timestamp completed;
        String ticketCode;
        String ticketStatus;
        try (ResultSet rs = header.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            status = rs.getString("journey_status");
            started = rs.getTimestamp("started_at");
            completed = rs.getTimestamp("completed_at");
            ticketCode = rs.getString("ticket_code");
            ticketStatus = rs.getString("ticket_status");
        }
        sequence.setInt(1, journeyId);
        sequence.setInt(2, passengerId);
        List<String> lines = new ArrayList<>();
        try (ResultSet rs = sequence.executeQuery()) {
            while (rs.next()) {
                String lineNames = rs.getString("line_names");
                String name = rs.getString("station_name");
                lines.add(rs.getInt("stop_order") + ". " + name
                        + (lineNames == null || lineNames.isBlank() ? "" : " · " + lineNames));
            }
        }
        return new JourneyDetail(
                journeyId,
                status,
                started == null ? null : started.toLocalDateTime(),
                completed == null ? null : completed.toLocalDateTime(),
                ticketCode,
                ticketStatus,
                lines);
    }
}

public int addRoute(String routeName, String routeType) throws SQLException {
    if (routeName == null || routeName.trim().isEmpty()) {
        throw new IllegalArgumentException("Route name cannot be empty.");
    }

    if (!List.of("SHORTEST", "MIN_INTERCHANGE", "FASTEST")
            .contains(routeType)) {
        throw new IllegalArgumentException("Invalid route type.");
    }

    String sql = """
            INSERT INTO routes (route_name, route_type, active)
            VALUES (?, ?, 1)
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(
                 sql, Statement.RETURN_GENERATED_KEYS)) {

        ps.setString(1, routeName.trim());
        ps.setString(2, routeType);

        ps.executeUpdate();

        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
    }

    throw new SQLException("Route ID was not generated.");
}
public boolean updateRoute(
        int routeId,
        String routeName,
        String routeType) throws SQLException {

    if (routeId <= 0) {
        throw new IllegalArgumentException("Invalid route ID.");
    }

    if (routeName == null || routeName.trim().isEmpty()) {
        throw new IllegalArgumentException("Route name cannot be empty.");
    }

    if (!List.of("SHORTEST", "MIN_INTERCHANGE", "FASTEST")
            .contains(routeType)) {
        throw new IllegalArgumentException("Invalid route type.");
    }

    String sql = """
            UPDATE routes
            SET route_name = ?, route_type = ?
            WHERE route_id = ?
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, routeName.trim());
        ps.setString(2, routeType);
        ps.setInt(3, routeId);

        return ps.executeUpdate() > 0;
    }
}
public boolean deactivateRoute(int routeId) throws SQLException {
    if (routeId <= 0) {
        throw new IllegalArgumentException("Invalid route ID.");
    }

    String sql = """
            UPDATE routes
            SET active = 0
            WHERE route_id = ? AND active = 1
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, routeId);
        return ps.executeUpdate() > 0;
    }
}
// Get active routes for Route Station Management
public List<String[]> getActiveRoutesForStationManagement()
        throws SQLException {

    List<String[]> routes = new ArrayList<>();

    String sql = """
            SELECT route_id, route_name
            FROM routes
            WHERE active = 1
            ORDER BY route_id
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {
            routes.add(new String[]{
                    String.valueOf(rs.getInt("route_id")),
                    rs.getString("route_name")
            });
        }
    }

    return routes;
}


// Get stations assigned to a particular route
public List<String[]> getStationsByRoute(int routeId)
        throws SQLException {

    List<String[]> stations = new ArrayList<>();

    String sql = """
            SELECT
                rs.station_id,
                s.station_name,
                rs.stop_order,
                rs.distance_from_start
            FROM route_stations rs
            JOIN stations s
                ON rs.station_id = s.station_id
            WHERE rs.route_id = ?
            ORDER BY rs.stop_order
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setInt(1, routeId);

        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stations.add(new String[]{
                        String.valueOf(rs.getInt("station_id")),
                        rs.getString("station_name"),
                        String.valueOf(rs.getInt("stop_order")),
                        String.valueOf(
                                rs.getBigDecimal("distance_from_start"))
                });
            }
        }
    }

    return stations;
}


// Add a station to a route
public boolean addStationToRoute(
        int routeId,
        int stationId,
        int stopOrder,
        double distanceFromStart) throws SQLException {

    if (routeId <= 0 || stationId <= 0) {
        throw new IllegalArgumentException(
                "Route and station must be valid.");
    }

    String routeSql = """
            SELECT COUNT(*)
            FROM routes
            WHERE route_id = ? AND active = 1
            """;

    String stationSql = """
            SELECT COUNT(*)
            FROM stations
            WHERE station_id = ? AND status = 'OPERATIONAL'
            """;

    String insertSql = """
            INSERT INTO route_stations
                (route_id, station_id, stop_order, distance_from_start)
            VALUES (?, ?, ?, ?)
            """;

    try (Connection con = DBConnection.getConnection()) {

        try (PreparedStatement ps = con.prepareStatement(routeSql)) {
            ps.setInt(1, routeId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt(1) == 0) {
                    throw new IllegalArgumentException(
                            "Active route not found.");
                }
            }
        }

        try (PreparedStatement ps = con.prepareStatement(stationSql)) {
            ps.setInt(1, stationId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt(1) == 0) {
                    throw new IllegalArgumentException(
                            "Operational station not found.");
                }
            }
        }

        String duplicateOrderSql = """
                SELECT COUNT(*)
                FROM route_stations
                WHERE route_id = ? AND stop_order = ?
                """;

        try (PreparedStatement ps =
                     con.prepareStatement(duplicateOrderSql)) {
            ps.setInt(1, routeId);
            ps.setInt(2, stopOrder);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new IllegalArgumentException(
                            "This stop order is already used by the route.");
                }
            }
        }

        Double previousDistance = neighbourDistance(
                con, routeId, stopOrder, true);
        Double nextDistance = neighbourDistance(
                con, routeId, stopOrder, false);
        com.metromind.service.RouteStopRules.validate(
                stopOrder, distanceFromStart, previousDistance, nextDistance);

        try (PreparedStatement ps =
                     con.prepareStatement(insertSql)) {

            ps.setInt(1, routeId);
            ps.setInt(2, stationId);
            ps.setInt(3, stopOrder);
            ps.setDouble(4, distanceFromStart);

            return ps.executeUpdate() == 1;
        }
    }
}

private Double neighbourDistance(
        Connection con,
        int routeId,
        int stopOrder,
        boolean previous) throws SQLException {

    String sql = previous
            ? """
                SELECT distance_from_start
                FROM route_stations
                WHERE route_id = ? AND stop_order < ?
                ORDER BY stop_order DESC
                LIMIT 1
                """
            : """
                SELECT distance_from_start
                FROM route_stations
                WHERE route_id = ? AND stop_order > ?
                ORDER BY stop_order ASC
                LIMIT 1
                """;

    try (PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setInt(1, routeId);
        ps.setInt(2, stopOrder);
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getDouble("distance_from_start");
            }
        }
    }
    return null;
}


// Remove a station from a route
public boolean removeStationFromRoute(
        int routeId,
        int stationId) throws SQLException {

    if (routeId <= 0 || stationId <= 0) {
        throw new IllegalArgumentException(
                "Route and station ids must be positive.");
    }

    String guardSql = """
            SELECT COUNT(*)
            FROM journeys
            WHERE route_id = ?
              AND journey_status IN ('PLANNED', 'IN_PROGRESS')
              AND (source_station_id = ? OR destination_station_id = ?)
            """;

    String deleteSql = """
            DELETE FROM route_stations
            WHERE route_id = ? AND station_id = ?
            """;

    try (Connection con = DBConnection.getConnection()) {
        try (PreparedStatement ps = con.prepareStatement(guardSql)) {
            ps.setInt(1, routeId);
            ps.setInt(2, stationId);
            ps.setInt(3, stationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new SQLException(
                            "This stop is still used by a planned or in-progress journey on this route.");
                }
            }
        }

        try (PreparedStatement ps = con.prepareStatement(deleteSql)) {
            ps.setInt(1, routeId);
            ps.setInt(2, stationId);
            return ps.executeUpdate() == 1;
        }
    }
}
}
