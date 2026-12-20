package com.metromind.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.metromind.model.DashboardOverview;
import com.metromind.util.DBConnection;

public class DashboardDAO {

    public DashboardOverview loadOverview() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Counts counts = loadCounts(con);
            return new DashboardOverview(
                    counts.totalStations,
                    counts.operationalStations,
                    counts.totalRoutes,
                    counts.physicalLines,
                    counts.runningTrains,
                    counts.registeredPassengers,
                    counts.ticketsToday,
                    counts.bookedTickets,
                    counts.ticketFareTotal,
                    counts.cardFareCollected,
                    counts.metroCardRechargeTotal,
                    counts.openMaintenance,
                    counts.activeEmergencies,
                    loadRecentTickets(con),
                    loadTrainStatuses(con));
        }
    }

    private Counts loadCounts(Connection con) throws SQLException {
        String sql = """
                SELECT
                  (SELECT COUNT(*) FROM stations) AS total_stations,
                  (SELECT COUNT(*) FROM stations WHERE status = 'OPERATIONAL') AS operational_stations,
                  (SELECT COUNT(*) FROM routes) AS total_routes,
                  (SELECT COUNT(*) FROM metro_lines WHERE line_status = 'ACTIVE') AS physical_lines,
                  (SELECT COUNT(*) FROM trains WHERE status = 'RUNNING') AS running_trains,
                  (SELECT COUNT(*) FROM passengers) AS registered_passengers,
                  (SELECT COUNT(*) FROM tickets WHERE DATE(booked_at) = CURRENT_DATE) AS tickets_today,
                  (SELECT COUNT(*) FROM tickets
                        WHERE ticket_status = 'BOOKED'
                          AND COALESCE(expires_at, TIMESTAMPADD(MINUTE, 150, booked_at))
                              > CURRENT_TIMESTAMP) AS booked_tickets,
                  (SELECT COALESCE(SUM(fare), 0) FROM tickets
                        WHERE ticket_status IN ('BOOKED', 'USED')) AS ticket_fare_total,
                  (SELECT COALESCE(SUM(amount), 0) FROM transactions
                        WHERE transaction_type = 'FARE_DEDUCTION') AS card_fare_collected,
                  (SELECT COALESCE(SUM(amount), 0) FROM transactions
                        WHERE transaction_type = 'RECHARGE') AS metrocard_recharge_total,
                  (SELECT COUNT(*) FROM maintenance
                        WHERE maintenance_status IN ('PENDING', 'IN_PROGRESS')) AS open_maintenance,
                  (SELECT COUNT(*) FROM emergencies
                        WHERE emergency_status <> 'RESOLVED') AS active_emergencies
                """;
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Counts.zeros();
            }
            return new Counts(
                    rs.getInt("total_stations"),
                    rs.getInt("operational_stations"),
                    rs.getInt("total_routes"),
                    rs.getInt("physical_lines"),
                    rs.getInt("running_trains"),
                    rs.getInt("registered_passengers"),
                    rs.getInt("tickets_today"),
                    rs.getInt("booked_tickets"),
                    scale(rs.getBigDecimal("ticket_fare_total")),
                    scale(rs.getBigDecimal("card_fare_collected")),
                    scale(rs.getBigDecimal("metrocard_recharge_total")),
                    rs.getInt("open_maintenance"),
                    rs.getInt("active_emergencies"));
        }
    }

    private List<String> loadRecentTickets(Connection con) throws SQLException {
        String sql = """
                SELECT ticket_code, ticket_status, fare, booked_at
                FROM tickets
                ORDER BY booked_at DESC
                LIMIT 8
                """;
        List<String> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(rs.getString("ticket_code")
                        + " · "
                        + rs.getString("ticket_status")
                        + " · Rs "
                        + scale(rs.getBigDecimal("fare")).toPlainString());
            }
        }
        return List.copyOf(rows);
    }

    private List<String> loadTrainStatuses(Connection con) throws SQLException {
        String sql = """
                SELECT train_number, train_name, status
                FROM trains
                ORDER BY train_number
                LIMIT 8
                """;
        List<String> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(rs.getString("train_number")
                        + " "
                        + rs.getString("train_name")
                        + " · "
                        + rs.getString("status"));
            }
        }
        return List.copyOf(rows);
    }

    private static BigDecimal scale(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private record Counts(
            int totalStations,
            int operationalStations,
            int totalRoutes,
            int physicalLines,
            int runningTrains,
            int registeredPassengers,
            int ticketsToday,
            int bookedTickets,
            BigDecimal ticketFareTotal,
            BigDecimal cardFareCollected,
            BigDecimal metroCardRechargeTotal,
            int openMaintenance,
            int activeEmergencies) {
        static Counts zeros() {
            return new Counts(0, 0, 0, 0, 0, 0, 0, 0,
                    BigDecimal.ZERO.setScale(2),
                    BigDecimal.ZERO.setScale(2),
                    BigDecimal.ZERO.setScale(2),
                    0, 0);
        }
    }
}
