package com.metromind.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Read-only check that JDBC is using the metromind catalog.
 */
public final class DatabaseProbe {

    public static final String REQUIRED_CATALOG = "metromind";

    private DatabaseProbe() {
    }

    public record Result(String catalog, boolean ok, String message) {
    }

    public static Result probe() {
        try (Connection con = DBConnection.getConnection()) {
            String catalog = con.getCatalog();
            if (!REQUIRED_CATALOG.equalsIgnoreCase(catalog)) {
                return new Result(catalog, false,
                        "Connected catalog is not metromind. Check METROMIND_DB_URL.");
            }
            // Check the final demo schema, not just the presence of a catalog.
            try (PreparedStatement ps = con.prepareStatement("""
                    SELECT COUNT(*) FROM information_schema.tables
                    WHERE table_schema = ? AND table_name IN (
                        'users', 'passengers', 'stations', 'routes', 'route_stations',
                        'trains', 'tickets', 'journeys', 'metro_cards', 'transactions',
                        'crowd_status', 'emergencies', 'maintenance', 'system_logs',
                        'metro_lines', 'metro_line_stations', 'service_patterns',
                        'train_runs', 'train_stop_events', 'network_meta', 'ticket_refunds'
                    )
                    """)) {
                ps.setString(1, REQUIRED_CATALOG);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) != 21) {
                        return new Result(catalog, false,
                                "Incomplete schema. Check the base schema and migrations 001–005 in README.md.");
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement("""
                    SELECT (SELECT COUNT(*) FROM information_schema.columns
                              WHERE table_schema = ? AND table_name = 'tickets'
                                AND column_name = 'expires_at') AS expiry,
                           (SELECT COUNT(*) FROM information_schema.statistics
                              WHERE table_schema = ? AND non_unique = 0 AND (
                                (table_name = 'tickets' AND index_name = 'uq_tickets_journey_id')
                                OR (table_name = 'metro_cards' AND index_name = 'uq_metro_cards_passenger_id')
                              )) AS constraints_found
                    """)) {
                ps.setString(1, REQUIRED_CATALOG);
                ps.setString(2, REQUIRED_CATALOG);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) != 1 || rs.getInt(2) != 2) {
                        return new Result(catalog, false,
                                "Incomplete schema. Check migrations 002 and 003 in README.md.");
                    }
                }
            }
            return new Result(catalog, true,
                    "Connected to metromind.");
        } catch (SQLException error) {
            return new Result(null, false, sanitized(error));
        }
    }

    static String sanitized(SQLException error) {
        String message = error.getMessage();
        if (message == null) {
            return "Could not connect to the MetroMind database.";
        }
        String lower = message.toLowerCase();
        if (lower.contains("password") || message.contains("@")
                || lower.contains("access denied")) {
            return "Could not connect to the MetroMind database. "
                    + "Check METROMIND_DB_URL, METROMIND_DB_USER, and METROMIND_DB_PASSWORD.";
        }
        return message;
    }
}
