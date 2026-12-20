package com.metromind.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.metromind.network.DelhiMetroSample;
import com.metromind.util.DBConnection;

/**
 * Opt-in academic seed. Does not touch users, passengers, cards, tickets, or journeys.
 */
public class DelhiMetroSeedService {

    public record Result(int insertedStations, int reusedStations, int lines, int trains, List<String> notes) {
    }

    public Result seed() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            if (!"metromind".equalsIgnoreCase(con.getCatalog())) {
                throw new SQLException("Seed refused: catalog is not metromind.");
            }
            con.setAutoCommit(false);
            boolean locked = false;
            try {
                locked = lock(con);
                if (!locked) {
                    throw new SQLException("Could not obtain seed lock.");
                }
                Map<String, Integer> stations = new LinkedHashMap<>();
                int inserted = 0;
                int reused = 0;
                List<String> notes = new ArrayList<>();
                for (String name : uniqueNames()) {
                    Match match = resolveStation(con, name, DelhiMetroSample.code(name));
                    stations.put(name, match.stationId());
                    if (match.inserted()) {
                        inserted++;
                    } else {
                        reused++;
                    }
                }
                int blueId = upsertLine(con, DelhiMetroSample.BLUE_CODE, "Blue Line",
                        DelhiMetroSample.BLUE_COLOR,
                        "Partial Line 3 sample: Yamuna Bank to Noida Sector 34.");
                int magentaId = upsertLine(con, DelhiMetroSample.MAGENTA_CODE, "Magenta Line",
                        DelhiMetroSample.MAGENTA_COLOR,
                        "Partial Line 8 sample: Kalkaji Mandir to Botanical Garden.");
                replaceStops(con, blueId, DelhiMetroSample.BLUE_STOPS, stations);
                replaceStops(con, magentaId, DelhiMetroSample.MAGENTA_STOPS, stations);
                activateLine(con, blueId);
                activateLine(con, magentaId);
                upsertPattern(con, blueId, "BLUE-FWD", "FORWARD", LocalTime.of(8, 0));
                upsertPattern(con, blueId, "BLUE-REV", "REVERSE", LocalTime.of(8, 0));
                upsertPattern(con, magentaId, "MAGENTA-FWD", "FORWARD", LocalTime.of(8, 5));
                upsertPattern(con, magentaId, "MAGENTA-REV", "REVERSE", LocalTime.of(8, 5));
                syncCompatibilityRoute(con, "Blue Line sample corridor",
                        DelhiMetroSample.BLUE_STOPS, stations);
                syncCompatibilityRoute(con, "Magenta Line sample corridor",
                        DelhiMetroSample.MAGENTA_STOPS, stations);
                int botanical = stations.get(DelhiMetroSample.INTERCHANGE);
                int trains = 0;
                trains += upsertTrain(con, "MM-BL-101", "Blue Line Demo Forward",
                        stations.get("Yamuna Bank"));
                trains += upsertTrain(con, "MM-BL-102", "Blue Line Demo Reverse",
                        stations.get("Noida Sector 34"));
                trains += upsertTrain(con, "MM-MG-201", "Magenta Line Demo Forward",
                        stations.get("Kalkaji Mandir"));
                trains += upsertTrain(con, "MM-MG-202", "Magenta Line Demo Reverse",
                        botanical);
                notes.add("Botanical Garden station_id=" + botanical + " is the canonical interchange.");
                con.commit();
                return new Result(inserted, reused, 2, trains, notes);
            } catch (SQLException error) {
                con.rollback();
                throw error;
            } finally {
                if (locked) {
                    unlock(con);
                }
                con.setAutoCommit(true);
            }
        }
    }

    private List<String> uniqueNames() {
        LinkedHashMap<String, Boolean> names = new LinkedHashMap<>();
        DelhiMetroSample.BLUE_STOPS.forEach(name -> names.put(name, true));
        DelhiMetroSample.MAGENTA_STOPS.forEach(name -> names.put(name, true));
        return List.copyOf(names.keySet());
    }

    private record Match(int stationId, boolean inserted) {
    }

    private Match resolveStation(Connection con, String name, String code) throws SQLException {
        try (PreparedStatement byName = con.prepareStatement(
                "SELECT station_id, station_code FROM stations WHERE station_name = ?");
             PreparedStatement byCode = con.prepareStatement(
                     "SELECT station_id, station_name FROM stations WHERE station_code = ?")) {
            byName.setString(1, name);
            try (ResultSet rs = byName.executeQuery()) {
                if (rs.next()) {
                    String existing = rs.getString("station_code");
                    if (existing != null && !existing.equalsIgnoreCase(code)) {
                        throw new SQLException(
                                "Station name '" + name + "' already exists with code "
                                + existing + ". Seed stopped.");
                    }
                    return new Match(rs.getInt("station_id"), false);
                }
            }
            byCode.setString(1, code);
            try (ResultSet rs = byCode.executeQuery()) {
                if (rs.next()) {
                    String existingName = rs.getString("station_name");
                    if (!name.equalsIgnoreCase(existingName)) {
                        throw new SQLException(
                                "Station code " + code + " belongs to '" + existingName
                                + "'. Seed stopped.");
                    }
                    return new Match(rs.getInt("station_id"), false);
                }
            }
        }
        try (PreparedStatement insert = con.prepareStatement(
                """
                INSERT INTO stations (station_code, station_name, location, status)
                VALUES (?, ?, 'Delhi Metro sample corridor (academic)', 'OPERATIONAL')
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, code);
            insert.setString(2, name);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Station id was not generated.");
                }
                return new Match(keys.getInt(1), true);
            }
        }
    }

    private int upsertLine(
            Connection con,
            String code,
            String name,
            String color,
            String description) throws SQLException {
        try (PreparedStatement select = con.prepareStatement(
                "SELECT line_id FROM metro_lines WHERE line_code = ?")) {
            select.setString(1, code);
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        try (PreparedStatement insert = con.prepareStatement(
                """
                INSERT INTO metro_lines
                (line_code, line_name, display_color, description, line_status, coverage, academic_note)
                VALUES (?, ?, ?, ?, 'DRAFT', 'PARTIAL',
                        'Academic sample corridor. Not a complete DMRC line.')
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, code);
            insert.setString(2, name);
            insert.setString(3, color);
            insert.setString(4, description);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Line id was not generated.");
                }
                return keys.getInt(1);
            }
        }
    }

    private void replaceStops(
            Connection con,
            int lineId,
            List<String> names,
            Map<String, Integer> stations) throws SQLException {
        try (PreparedStatement delete = con.prepareStatement(
                "DELETE FROM metro_line_stations WHERE line_id = ?")) {
            delete.setInt(1, lineId);
            delete.executeUpdate();
        }
        try (PreparedStatement insert = con.prepareStatement(
                """
                INSERT INTO metro_line_stations
                (line_id, station_id, stop_order, travel_seconds_from_previous, dwell_seconds, stop_status)
                VALUES (?, ?, ?, ?, 30, 'OPERATIONAL')
                """)) {
            for (int i = 0; i < names.size(); i++) {
                insert.setInt(1, lineId);
                insert.setInt(2, stations.get(names.get(i)));
                insert.setInt(3, i + 1);
                insert.setInt(4, i == 0 ? 0 : 150);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private void activateLine(Connection con, int lineId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE metro_lines SET line_status = 'ACTIVE' WHERE line_id = ?")) {
            ps.setInt(1, lineId);
            ps.executeUpdate();
        }
    }

    private void upsertPattern(
            Connection con,
            int lineId,
            String code,
            String direction,
            LocalTime first) throws SQLException {
        try (PreparedStatement select = con.prepareStatement(
                "SELECT pattern_id FROM service_patterns WHERE pattern_code = ?")) {
            select.setString(1, code);
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    return;
                }
            }
        }
        try (PreparedStatement insert = con.prepareStatement(
                """
                INSERT INTO service_patterns
                (line_id, pattern_code, direction, active, first_departure, headway_minutes)
                VALUES (?, ?, ?, 1, ?, 10)
                """)) {
            insert.setInt(1, lineId);
            insert.setString(2, code);
            insert.setString(3, direction);
            insert.setTime(4, Time.valueOf(first));
            insert.executeUpdate();
        }
    }

    private void syncCompatibilityRoute(
            Connection con,
            String routeName,
            List<String> names,
            Map<String, Integer> stations) throws SQLException {
        Integer routeId;
        try (PreparedStatement select = con.prepareStatement(
                "SELECT route_id FROM routes WHERE route_name = ?")) {
            select.setString(1, routeName);
            try (ResultSet rs = select.executeQuery()) {
                routeId = rs.next() ? rs.getInt(1) : null;
            }
        }
        if (routeId == null) {
            try (PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO routes (route_name, route_type, active) VALUES (?, 'SHORTEST', 1)",
                    Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, routeName);
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    keys.next();
                    routeId = keys.getInt(1);
                }
            }
        }
        try (PreparedStatement delete = con.prepareStatement(
                "DELETE FROM route_stations WHERE route_id = ?")) {
            delete.setInt(1, routeId);
            delete.executeUpdate();
        }
        try (PreparedStatement insert = con.prepareStatement(
                """
                INSERT INTO route_stations (route_id, station_id, stop_order, distance_from_start)
                VALUES (?, ?, ?, ?)
                """)) {
            for (int i = 0; i < names.size(); i++) {
                insert.setInt(1, routeId);
                insert.setInt(2, stations.get(names.get(i)));
                insert.setInt(3, i + 1);
                insert.setDouble(4, i * 1.5);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private int upsertTrain(
            Connection con,
            String number,
            String name,
            int stationId) throws SQLException {
        try (PreparedStatement select = con.prepareStatement(
                "SELECT train_id FROM trains WHERE train_number = ?")) {
            select.setString(1, number);
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    return 0;
                }
            }
        }
        try (PreparedStatement insert = con.prepareStatement(
                """
                INSERT INTO trains (train_number, train_name, capacity, status, current_station_id)
                VALUES (?, ?, 1000, 'STOPPED', ?)
                """)) {
            insert.setString(1, number);
            insert.setString(2, name);
            insert.setInt(3, stationId);
            insert.executeUpdate();
            return 1;
        }
    }

    private boolean lock(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT GET_LOCK('metromind_delhi_seed', 10)");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) == 1;
        }
    }

    private void unlock(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT RELEASE_LOCK('metromind_delhi_seed')")) {
            ps.executeQuery();
        }
    }
}
