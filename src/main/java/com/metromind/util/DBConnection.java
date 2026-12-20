package com.metromind.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {

    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = System.getenv("METROMIND_DB_URL");
        String user = System.getenv("METROMIND_DB_USER");
        String password = System.getenv("METROMIND_DB_PASSWORD");
        validateConfiguration(url, user, password);

        try {
            return DriverManager.getConnection(url.trim(), user, password);
        } catch (SQLException connectionError) {
            SQLException safe = new SQLException(
                    "Could not connect to the MetroMind database. "
                            + "Check that MySQL is running and that "
                            + "METROMIND_DB_URL, METROMIND_DB_USER, and "
                            + "METROMIND_DB_PASSWORD are set.");
            safe.initCause(connectionError);
            throw safe;
        }
    }

    static void validateConfiguration(String url, String user, String password)
            throws SQLException {

        if (url == null || url.isBlank()
                || user == null || user.isBlank()
                || password == null) {
            throw new SQLException(
                    "Database configuration is incomplete. Set "
                            + "METROMIND_DB_URL, METROMIND_DB_USER, and "
                            + "METROMIND_DB_PASSWORD.");
        }

        String trimmed = url.trim();
        if (!trimmed.regionMatches(true, 0, "jdbc:mysql://", 0, "jdbc:mysql://".length())) {
            throw new SQLException("METROMIND_DB_URL must be a jdbc:mysql URL.");
        }

        int authorityStart = trimmed.indexOf("://") + 3;
        int pathStart = trimmed.indexOf('/', authorityStart);
        if (pathStart < 0) {
            throw new SQLException(
                    "METROMIND_DB_URL must include the metromind database name.");
        }
        String authority = trimmed.substring(authorityStart, pathStart);
        if (authority.contains("@")) {
            throw new SQLException(
                    "METROMIND_DB_URL must not contain credentials. "
                            + "Use METROMIND_DB_USER and METROMIND_DB_PASSWORD.");
        }

        String path = trimmed.substring(pathStart + 1);
        int query = path.indexOf('?');
        String catalog = query < 0 ? path : path.substring(0, query);
        int slash = catalog.indexOf('/');
        if (slash >= 0) {
            catalog = catalog.substring(0, slash);
        }
        if (!"metromind".equalsIgnoreCase(catalog)) {
            throw new SQLException(
                    "METROMIND_DB_URL must select the metromind database.");
        }
    }
}
