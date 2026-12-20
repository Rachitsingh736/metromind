package com.metromind.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.metromind.model.MetroCard;
import com.metromind.util.DBConnection;

public class MetroCardDAO {

    public MetroCard issueCard(int passengerId) throws SQLException {

        if (passengerId <= 0) {
            throw new IllegalArgumentException("Invalid passenger ID.");
        }

        String cardNumber = "MMC-" +
                UUID.randomUUID().toString()
                        .replace("-", "")
                        .substring(0, 12).toUpperCase();

        String existingSql = """
                SELECT card_id
                FROM metro_cards
                WHERE passenger_id = ?
                LIMIT 1
                """;

        String sql = """
                INSERT INTO metro_cards
                (card_number, passenger_id, balance, card_status)
                VALUES (?, ?, 0.00, 'ACTIVE')
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement existing = con.prepareStatement(existingSql);
             PreparedStatement ps = con.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            existing.setInt(1, passengerId);
            try (ResultSet found = existing.executeQuery()) {
                if (found.next()) {
                    throw new SQLException(
                            "This passenger already has a MetroCard. "
                                    + "Replacement is not implemented in this version.");
                }
            }

            ps.setString(1, cardNumber);
            ps.setInt(2, passengerId);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return getCardById(rs.getInt(1));
                }
            }
        }

        throw new SQLException("Card issuance failed.");
    }

    public MetroCard getCardByPassenger(int passengerId)
            throws SQLException {

        String sql = """
                SELECT * FROM metro_cards
                WHERE passenger_id = ?
                ORDER BY card_id DESC LIMIT 1
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, passengerId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapCard(rs);
            }
        }

        return null;
    }

    public MetroCard getCardById(int cardId) throws SQLException {

        String sql = "SELECT * FROM metro_cards WHERE card_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, cardId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapCard(rs);
            }
        }

        return null;
    }

    public boolean recharge(int cardId, int passengerId, BigDecimal amount)
            throws SQLException {

        BigDecimal validAmount = com.metromind.service.RechargeRules.requireValidAmount(amount);
        if (cardId <= 0 || passengerId <= 0) {
            throw new IllegalArgumentException("Card and passenger ids are required.");
        }

        String lockSql = """
                SELECT card_id, passenger_id, card_status, balance
                FROM metro_cards
                WHERE card_id = ?
                FOR UPDATE
                """;

        String updateSql = """
                UPDATE metro_cards
                SET balance = balance + ?
                WHERE card_id = ? AND card_status = 'ACTIVE' AND passenger_id = ?
                """;

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                try (PreparedStatement lock = con.prepareStatement(lockSql)) {
                    lock.setInt(1, cardId);
                    try (ResultSet rs = lock.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Card not found.");
                        }
                        if (rs.getInt("passenger_id") != passengerId) {
                            throw new SQLException("This MetroCard belongs to another passenger.");
                        }
                        if (!"ACTIVE".equalsIgnoreCase(rs.getString("card_status"))) {
                            throw new SQLException("Card not found or not active.");
                        }
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setBigDecimal(1, validAmount);
                    ps.setInt(2, cardId);
                    ps.setInt(3, passengerId);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Card not found or not active.");
                    }
                }

                insertTransaction(con, cardId, null, "RECHARGE", validAmount);
                con.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public boolean deductFare(int cardId, BigDecimal fare,
                              Integer ticketId) throws SQLException {

        validateAmount(fare);

        String updateSql = """
                UPDATE metro_cards
                SET balance = balance - ?
                WHERE card_id = ?
                  AND card_status = 'ACTIVE'
                  AND balance >= ?
                """;

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                try (PreparedStatement ps =
                             con.prepareStatement(updateSql)) {

                    ps.setBigDecimal(1, fare);
                    ps.setInt(2, cardId);
                    ps.setBigDecimal(3, fare);

                    if (ps.executeUpdate() != 1) {
                        throw new SQLException(
                                "Insufficient balance or inactive card.");
                    }
                }

                insertTransaction(con, cardId, ticketId,
                        "FARE_DEDUCTION", fare);

                con.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public boolean updateCardStatus(int cardId, String status)
            throws SQLException {

        if (!List.of("ACTIVE", "BLOCKED", "EXPIRED").contains(status)) {
            throw new IllegalArgumentException("Invalid card status.");
        }

        String sql = """
                UPDATE metro_cards
                SET card_status = ?
                WHERE card_id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, cardId);

            return ps.executeUpdate() == 1;
        }
    }

    public List<String[]> getTransactionHistory(int cardId)
            throws SQLException {
        List<String[]> history = new ArrayList<>();
        for (com.metromind.model.CardTransaction row : listTransactions(cardId)) {
            history.add(new String[]{
                    row.type(),
                    row.amount() == null ? "0.00" : row.amount().toPlainString(),
                    com.metromind.util.DateFormats.dateTime(row.time())
            });
        }
        return history;
    }

    public List<com.metromind.model.CardTransaction> listTransactions(int cardId)
            throws SQLException {

        List<com.metromind.model.CardTransaction> history = new ArrayList<>();
        String sql = """
                SELECT transaction_id, transaction_type, amount,
                       transaction_time, ticket_id
                FROM transactions
                WHERE card_id = ?
                ORDER BY transaction_time DESC, transaction_id DESC
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cardId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp when = rs.getTimestamp("transaction_time");
                    Integer ticket = rs.getObject("ticket_id", Integer.class);
                    history.add(new com.metromind.model.CardTransaction(
                            rs.getInt("transaction_id"),
                            rs.getString("transaction_type"),
                            rs.getBigDecimal("amount"),
                            when == null ? null : when.toLocalDateTime(),
                            ticket));
                }
            }
        }
        return history;
    }

    private void insertTransaction(Connection con, int cardId,
                                   Integer ticketId, String type,
                                   BigDecimal amount) throws SQLException {

        String sql = """
                INSERT INTO transactions
                (card_id, ticket_id, transaction_type, amount)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cardId);

            if (ticketId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, ticketId);
            }

            ps.setString(3, type);
            ps.setBigDecimal(4, amount);
            ps.executeUpdate();
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero.");
        }
    }

    private MetroCard mapCard(ResultSet rs) throws SQLException {

        Timestamp timestamp = rs.getTimestamp("issued_at");

        return new MetroCard(
                rs.getInt("card_id"),
                rs.getString("card_number"),
                rs.getInt("passenger_id"),
                rs.getBigDecimal("balance"),
                rs.getString("card_status"),
                timestamp == null ? null : timestamp.toLocalDateTime()
        );
    }
}
