
package com.metromind.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.metromind.model.Ticket;
import com.metromind.service.BookingPolicy;
import com.metromind.service.FareService;
import com.metromind.service.JourneyLifecycle;
import com.metromind.service.RefundRules;
import com.metromind.service.TicketValidityService;
import com.metromind.util.DBConnection;
import com.metromind.util.DateFormats;

public class TicketDAO {

    public Ticket bookTicket(
            int passengerId,
            int journeyId,
            BigDecimal fare) throws SQLException {

        // Both clients must use the same atomic ticket, debit and ledger operation.
        var card = new MetroCardDAO().getCardByPassenger(passengerId);
        if (card == null) {
            throw new SQLException("Issue and recharge a MetroCard in the desktop app before booking.");
        }
        return bookTicketWithMetroCard(passengerId, journeyId, card.getCardId(), fare);
    }

public Ticket bookTicketWithMetroCard(
        int passengerId,
        int journeyId,
        int cardId,
        BigDecimal fare) throws SQLException {

    if (passengerId <= 0 || journeyId <= 0 || cardId <= 0) {
        throw new IllegalArgumentException("Invalid passenger, journey or card ID.");
    }

    if (fare == null || fare.signum() <= 0) {
        throw new IllegalArgumentException("Fare must be greater than zero.");
    }

    String cardSql = """
            SELECT balance, card_status
            FROM metro_cards
            WHERE card_id = ?
              AND passenger_id = ?
            FOR UPDATE
            """;

    String ticketSql = """
            INSERT INTO tickets
            (ticket_code, passenger_id, journey_id, fare, ticket_status, expires_at)
            VALUES (?, ?, ?, ?, 'BOOKED', TIMESTAMPADD(MINUTE, 150, CURRENT_TIMESTAMP))
            """;

    String deductSql = """
            UPDATE metro_cards
            SET balance = balance - ?
            WHERE card_id = ?
              AND passenger_id = ?
              AND card_status = 'ACTIVE'
              AND balance >= ?
            """;

    String transactionSql = """
            INSERT INTO transactions
            (card_id, ticket_id, transaction_type, amount)
            VALUES (?, ?, 'FARE_DEDUCTION', ?)
            """;

    String ticketCode = "MM-" + UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, 12)
            .toUpperCase();

    try (Connection con = DBConnection.getConnection()) {
        con.setAutoCommit(false);

        try {
            Ticket existing = findExistingTicket(con, passengerId, journeyId);
            if (existing != null) {
                con.commit();
                return existing;
            }
            BigDecimal authoritativeFare = lockAuthoritativeFare(
                    con, passengerId, journeyId, fare);

            // Lock and verify the passenger's card.
            try (PreparedStatement ps = con.prepareStatement(cardSql)) {
                ps.setInt(1, cardId);
                ps.setInt(2, passengerId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException(
                                "Metro Card not found for this passenger.");
                    }

                    if (!"ACTIVE".equalsIgnoreCase(
                            rs.getString("card_status"))) {
                        throw new SQLException("Metro Card is not active.");
                    }

                    BigDecimal balance = rs.getBigDecimal("balance");

                    if (balance == null || balance.compareTo(authoritativeFare) < 0) {
                        throw new SQLException("Insufficient Metro Card balance.");
                    }
                }
            }

            // 3. Insert ticket.
            int ticketId;

            try (PreparedStatement ps = con.prepareStatement(
                    ticketSql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, ticketCode);
                ps.setInt(2, passengerId);
                ps.setInt(3, journeyId);
                ps.setBigDecimal(4, authoritativeFare);

                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Ticket booking failed.");
                }

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Ticket ID was not generated.");
                    }

                    ticketId = keys.getInt(1);
                }
            }

            // 4. Deduct fare from Metro Card.
            try (PreparedStatement ps = con.prepareStatement(deductSql)) {
                ps.setBigDecimal(1, authoritativeFare);
                ps.setInt(2, cardId);
                ps.setInt(3, passengerId);
                ps.setBigDecimal(4, authoritativeFare);

                if (ps.executeUpdate() != 1) {
                    throw new SQLException(
                            "Fare deduction failed. Please try again.");
                }
            }

            // 5. Record the fare deduction.
            try (PreparedStatement ps = con.prepareStatement(transactionSql)) {
                ps.setInt(1, cardId);
                ps.setInt(2, ticketId);
                ps.setBigDecimal(3, authoritativeFare);

                if (ps.executeUpdate() != 1) {
                    throw new SQLException(
                            "Fare transaction could not be recorded.");
                }
            }

            // 6. Commit all operations together.
            con.commit();

            return new Ticket(
                    ticketId,
                    ticketCode,
                    passengerId,
                    journeyId,
                    authoritativeFare,
                    "BOOKED",
                    LocalDateTime.now(),
                    null,
                    null,
                    null
            );

        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }
}

    /**
     * Idempotent retry: a BOOKED ticket is returned without charging again.
     * CANCELLED or USED tickets permanently consume the journey.
     */
    private Ticket findExistingTicket(
            Connection con,
            int passengerId,
            int journeyId) throws SQLException {

        String sql = """
                SELECT ticket_id, ticket_code, fare, ticket_status, booked_at, expires_at
                FROM tickets
                WHERE journey_id = ?
                  AND passenger_id = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, journeyId);
            ps.setInt(2, passengerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String status = rs.getString("ticket_status");
                Timestamp booked = rs.getTimestamp("booked_at");
                Timestamp expires = rs.getTimestamp("expires_at");
                LocalDateTime bookedAt = booked == null ? LocalDateTime.now() : booked.toLocalDateTime();
                LocalDateTime expiresAt = expires == null ? null : expires.toLocalDateTime();
                if ("BOOKED".equalsIgnoreCase(status)
                        && com.metromind.service.TicketValidityService.deadlinePassed(
                                bookedAt, expiresAt, LocalDateTime.now())) {
                    status = "EXPIRED";
                }
                if (!"BOOKED".equalsIgnoreCase(status)) {
                    throw new SQLException(
                            "This journey already has a "
                                    + status
                                    + " ticket. Plan a new journey to travel again.");
                }
                return new Ticket(
                        rs.getInt("ticket_id"),
                        rs.getString("ticket_code"),
                        passengerId,
                        journeyId,
                        rs.getBigDecimal("fare"),
                        status,
                        bookedAt,
                        null,
                        null,
                        null,
                        expiresAt);
            }
        }
    }

    private BigDecimal lockAuthoritativeFare(
            Connection con,
            int passengerId,
            int journeyId,
            BigDecimal suppliedFare) throws SQLException {

        String lockSql = """
                SELECT journey_status, route_id,
                       source_station_id, destination_station_id
                FROM journeys
                WHERE journey_id = ?
                  AND passenger_id = ?
                FOR UPDATE
                """;

        String status;
        int routeId;
        int sourceId;
        int destinationId;

        try (PreparedStatement ps = con.prepareStatement(lockSql)) {
            ps.setInt(1, journeyId);
            ps.setInt(2, passengerId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "No planned journey found for this passenger.");
                }
                status = rs.getString("journey_status");
                routeId = rs.getInt("route_id");
                if (rs.wasNull()) {
                    throw new SQLException("This journey has no route.");
                }
                sourceId = rs.getInt("source_station_id");
                destinationId = rs.getInt("destination_station_id");
            }
        }

        String distanceSql = """
                SELECT ABS(dest_rs.distance_from_start
                        - src_rs.distance_from_start) AS distance
                FROM route_stations src_rs
                JOIN route_stations dest_rs
                  ON dest_rs.route_id = src_rs.route_id
                WHERE src_rs.route_id = ?
                  AND src_rs.station_id = ?
                  AND dest_rs.station_id = ?
                """;

        double distance;
        try (PreparedStatement ps = con.prepareStatement(distanceSql)) {
            ps.setInt(1, routeId);
            ps.setInt(2, sourceId);
            ps.setInt(3, destinationId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "This journey's stations are not both on the route.");
                }
                distance = rs.getDouble("distance");
            }
        }

        String activeSql = """
                SELECT COUNT(*)
                FROM tickets
                WHERE journey_id = ?
                """;

        int activeTickets;
        try (PreparedStatement ps = con.prepareStatement(activeSql)) {
            ps.setInt(1, journeyId);
            try (ResultSet rs = ps.executeQuery()) {
                activeTickets = rs.next() ? rs.getInt(1) : 0;
            }
        }

        BookingPolicy.requireBookable(status, activeTickets);
        BigDecimal computed = new FareService().calculateFare(distance);
        BookingPolicy.requireAuthoritativeFare(suppliedFare, computed);
        return computed;
    }

    private void expireOverdue(Connection con) throws SQLException {
        String sql = """
                UPDATE tickets
                SET ticket_status = 'EXPIRED'
                WHERE ticket_status = 'BOOKED'
                  AND (
                        (expires_at IS NOT NULL AND expires_at <= CURRENT_TIMESTAMP)
                     OR (expires_at IS NULL
                         AND TIMESTAMPADD(MINUTE, 150, booked_at) <= CURRENT_TIMESTAMP)
                  )
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    public List<Ticket> getTicketsByPassenger(
            int passengerId) throws SQLException {

        String sql = """
                SELECT
                    t.ticket_id,
                    t.ticket_code,
                    t.passenger_id,
                    t.journey_id,
                    t.fare,
                    t.ticket_status,
                    t.booked_at,
                    t.expires_at,
                    r.route_name,
                    src.station_name AS source_station,
                    dest.station_name AS destination_station
                FROM tickets t
                JOIN journeys j
                    ON t.journey_id = j.journey_id
                JOIN routes r
                    ON j.route_id = r.route_id
                JOIN stations src
                    ON j.source_station_id = src.station_id
                JOIN stations dest
                    ON j.destination_station_id = dest.station_id
                WHERE t.passenger_id = ?
                ORDER BY t.booked_at DESC, t.ticket_id DESC
                """;

        List<Ticket> tickets = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        expireOverdue(con);
        ps.setInt(1, passengerId);

        try (ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                    tickets.add(mapTicket(rs));
                }
            }
        }

        return tickets;
    }

    /**
     * Test hook. When set, a cancellation that has already written its rows
     * throws this exception before commit so the transaction rolls back.
     */
    static volatile SQLException failureBeforeCommit;

    public record RefundQuote(
            boolean cancellable,
            BigDecimal fare,
            BigDecimal charge,
            BigDecimal refund,
            LocalDateTime bookedAt,
            String message) {
    }

    public record RefundOutcome(
            boolean cancelled,
            BigDecimal refund,
            BigDecimal balance,
            String message) {
    }

    public RefundQuote previewCancel(int passengerId, String ticketCode, LocalDateTime now)
            throws SQLException {
        if (now == null) {
            throw new IllegalArgumentException("A clock instant is required.");
        }
        LockedTicket ticket = readTicket(passengerId, ticketCode);
        if (ticket == null) {
            return new RefundQuote(false, null, null, null, null,
                    "This ticket belongs to another passenger or was not found.");
        }
        return quote(ticket, now);
    }

    public String refundDetail(int passengerId, String ticketCode) throws SQLException {
        String sql = """
                SELECT r.original_fare, r.cancellation_charge, r.refund_amount,
                       r.cancelled_at, r.refund_status
                FROM ticket_refunds r
                JOIN tickets t ON t.ticket_id = r.ticket_id
                WHERE t.passenger_id = ? AND t.ticket_code = ?
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, passengerId);
            ps.setString(2, ticketCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return "Cancelled: " + com.metromind.util.DateFormats.journeyTime(toLocal(rs.getTimestamp("cancelled_at")))
                        + "\nCancellation charge: ₹" + rs.getBigDecimal("cancellation_charge").toPlainString()
                        + "\nRefund to MetroCard: ₹" + rs.getBigDecimal("refund_amount").toPlainString()
                        + "\nRefund status: " + rs.getString("refund_status");
            }
        }
    }

    /**
     * Cancels one owned BOOKED ticket and, when the 30-minute window is open,
     * credits 80 percent of the fare. expectedRefund must match the recalculated
     * amount or the transaction rolls back.
     */
    public RefundOutcome cancelWithRefund(
            int passengerId,
            String ticketCode,
            LocalDateTime now,
            BigDecimal expectedRefund,
            Integer actorUserId) throws SQLException {

        if (passengerId <= 0 || ticketCode == null || ticketCode.isBlank()) {
            throw new IllegalArgumentException("Invalid passenger ID or ticket code.");
        }
        if (now == null || expectedRefund == null) {
            throw new IllegalArgumentException("Cancellation time and expected refund are required.");
        }
        Timestamp stamp = Timestamp.valueOf(now);
        try (Connection expiry = DBConnection.getConnection()) {
            expireOverdue(expiry);
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                expireOverdue(con);
                LockedTicket ticket = lockTicket(con, ticketCode.trim());
                if (ticket == null) {
                    con.rollback();
                    return new RefundOutcome(false, null, null, "Ticket not found.");
                }
                if (ticket.passengerId != passengerId) {
                    con.rollback();
                    return new RefundOutcome(false, null, null,
                            "This ticket belongs to another passenger.");
                }
                RefundQuote preview = quote(ticket, now);
                if (!preview.cancellable() || preview.refund() == null
                        || preview.refund().compareTo(expectedRefund) != 0) {
                    con.rollback();
                    return new RefundOutcome(false, preview.refund(), null,
                            preview.cancellable()
                                    ? "The refund amount changed. Review it again before confirming."
                                    : preview.message());
                }
                int cancelled = markCancelled(con, ticket.ticketId, passengerId, stamp);
                if (cancelled != 1) {
                    con.rollback();
                    return new RefundOutcome(false, null, null,
                            "Ticket could not be cancelled.");
                }
                int cardId = lockActiveCard(con, passengerId);
                if (!Integer.valueOf(cardId).equals(ticket.paidCardId)) {
                    throw new SQLException("The original payment card is unavailable.");
                }
                Integer transactionId = null;
                BigDecimal balance = null;
                if (preview.refund().signum() > 0) {
                    creditCard(con, cardId, preview.refund());
                    transactionId = insertRefundTransaction(con, cardId, ticket.ticketId, preview.refund());
                    balance = currentBalance(con, cardId);
                }
                insertRefundRow(con, ticket, preview, stamp, cardId, transactionId);
                insertCancelLog(con, actorUserId, ticket.ticketCode, preview.refund());
                SQLException injected = failureBeforeCommit;
                failureBeforeCommit = null;
                if (injected != null) {
                    throw injected;
                }
                con.commit();
                String message = preview.refund().signum() > 0
                        ? "Ticket cancelled successfully. ₹"
                                + preview.refund().toPlainString()
                                + " has been credited to your MetroCard."
                        : "Ticket cancelled. No refund was issued because the 30-minute window had passed.";
                return new RefundOutcome(true, preview.refund(), balance, message);
            } catch (SQLException | RuntimeException error) {
                con.rollback();
                throw error;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private RefundQuote quote(LockedTicket ticket, LocalDateTime now) {
        RefundRules.Outcome decision = RefundRules.decide(
                ticket.status, ticket.bookedAt, ticket.expiresAt, now, ticket.refundRecorded);
        if (decision == RefundRules.Outcome.REJECT) {
            String shown = TicketValidityService.displayStatus(
                    ticket.status, ticket.bookedAt, ticket.expiresAt, now);
            String message = switch (shown) {
                case "USED" -> "A used ticket cannot be cancelled.";
                case "EXPIRED" -> "An expired ticket cannot be cancelled.";
                case "CANCELLED" -> "This ticket is already cancelled.";
                default -> ticket.refundRecorded
                        ? "A refund was already recorded for this ticket."
                        : "This ticket cannot be cancelled.";
            };
            return new RefundQuote(false, ticket.fare, null, null, ticket.bookedAt, message);
        }
        if (ticket.paidCardId == null) {
            return new RefundQuote(false, ticket.fare, null, null, ticket.bookedAt,
                    "The original MetroCard payment could not be confirmed. Ask an administrator to review it.");
        }
        boolean refunds = decision == RefundRules.Outcome.REFUND;
        BigDecimal refund = refunds ? RefundRules.refundAmount(ticket.fare) : BigDecimal.ZERO.setScale(2);
        BigDecimal charge = refunds
                ? RefundRules.cancellationCharge(ticket.fare)
                : ticket.fare.setScale(2, java.math.RoundingMode.HALF_UP);
        String message = refunds
                ? "Refund to MetroCard: ₹" + refund.toPlainString()
                : "Your 30-minute refund window has expired. No refund is available for this ticket.";
        return new RefundQuote(true, ticket.fare, charge, refund, ticket.bookedAt, message);
    }

    private LockedTicket readTicket(int passengerId, String ticketCode) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            LockedTicket ticket = lockTicket(con, ticketCode == null ? "" : ticketCode.trim());
            if (ticket == null || ticket.passengerId != passengerId) {
                return null;
            }
            return ticket;
        }
    }

    private static final class LockedTicket {
        int ticketId;
        int passengerId;
        String ticketCode;
        BigDecimal fare;
        String status;
        LocalDateTime bookedAt;
        LocalDateTime expiresAt;
        boolean refundRecorded;
        Integer paidCardId;
    }

    private LockedTicket lockTicket(Connection con, String ticketCode) throws SQLException {
        String sql = """
                SELECT ticket_id, passenger_id, ticket_code, fare, ticket_status, booked_at, expires_at
                FROM tickets
                WHERE ticket_code = ?
                FOR UPDATE
                """;
        LockedTicket ticket = null;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ticketCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                ticket = new LockedTicket();
                ticket.ticketId = rs.getInt("ticket_id");
                ticket.passengerId = rs.getInt("passenger_id");
                ticket.ticketCode = rs.getString("ticket_code");
                ticket.fare = rs.getBigDecimal("fare");
                ticket.status = rs.getString("ticket_status");
                ticket.bookedAt = toLocal(rs.getTimestamp("booked_at"));
                ticket.expiresAt = toLocal(rs.getTimestamp("expires_at"));
            }
        }
        if (ticket == null) {
            return null;
        }
        ticket.refundRecorded = refundExists(con, ticket.ticketId);
        // Older console bookings may have no debit. Do not invent a payment.
        try (PreparedStatement ps = con.prepareStatement("""
                SELECT x.card_id, x.amount, c.passenger_id
                FROM transactions x
                LEFT JOIN metro_cards c ON c.card_id = x.card_id
                WHERE x.ticket_id = ? AND x.transaction_type = 'FARE_DEDUCTION'
                FOR UPDATE
                """)) {
            ps.setInt(1, ticket.ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt("passenger_id") == ticket.passengerId
                        && rs.getBigDecimal("amount").compareTo(ticket.fare) == 0) {
                    int cardId = rs.getInt("card_id");
                    if (!rs.next()) {
                        ticket.paidCardId = cardId;
                    }
                }
            }
        }
        return ticket;
    }

    private static boolean refundExists(Connection con, int ticketId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM ticket_refunds WHERE ticket_id = ?")) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static int markCancelled(Connection con, int ticketId, int passengerId, Timestamp now)
            throws SQLException {
        String sql = """
                UPDATE tickets
                SET ticket_status = 'CANCELLED'
                WHERE ticket_id = ?
                  AND passenger_id = ?
                  AND ticket_status = 'BOOKED'
                  AND COALESCE(expires_at, TIMESTAMPADD(MINUTE, 150, booked_at)) > ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            ps.setInt(2, passengerId);
            ps.setTimestamp(3, now);
            return ps.executeUpdate();
        }
    }

    private static int lockActiveCard(Connection con, int passengerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                """
                SELECT card_id, card_status
                FROM metro_cards
                WHERE passenger_id = ?
                FOR UPDATE
                """)) {
            ps.setInt(1, passengerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !"ACTIVE".equalsIgnoreCase(rs.getString("card_status"))) {
                    throw new SQLException("An active MetroCard is required for this refund.");
                }
                return rs.getInt("card_id");
            }
        }
    }

    private static void creditCard(Connection con, int cardId, BigDecimal refund) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                """
                UPDATE metro_cards
                SET balance = balance + ?
                WHERE card_id = ?
                  AND card_status = 'ACTIVE'
                """)) {
            ps.setBigDecimal(1, refund);
            ps.setInt(2, cardId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The MetroCard balance was not credited.");
            }
        }
    }

    private static int insertRefundTransaction(
            Connection con, int cardId, int ticketId, BigDecimal refund) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                """
                INSERT INTO transactions (card_id, ticket_id, transaction_type, amount)
                VALUES (?, ?, 'REFUND', ?)
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cardId);
            ps.setInt(2, ticketId);
            ps.setBigDecimal(3, refund);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Refund transaction id was not generated.");
                }
                return keys.getInt(1);
            }
        }
    }

    private static BigDecimal currentBalance(Connection con, int cardId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT balance FROM metro_cards WHERE card_id = ?")) {
            ps.setInt(1, cardId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("MetroCard balance could not be read.");
                }
                return rs.getBigDecimal(1);
            }
        }
    }

    private static void insertRefundRow(
            Connection con,
            LockedTicket ticket,
            RefundQuote preview,
            Timestamp stamp,
            int cardId,
            Integer transactionId) throws SQLException {
        String sql = """
                INSERT INTO ticket_refunds
                (ticket_id, passenger_id, card_id, original_fare, cancellation_charge,
                 refund_amount, cancelled_at, refunded_at, transaction_id, refund_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ticket.ticketId);
            ps.setInt(2, ticket.passengerId);
            ps.setInt(3, cardId);
            ps.setBigDecimal(4, preview.fare());
            ps.setBigDecimal(5, preview.charge());
            ps.setBigDecimal(6, preview.refund());
            ps.setTimestamp(7, stamp);
            if (preview.refund().signum() > 0) {
                ps.setTimestamp(8, stamp);
                ps.setInt(9, transactionId);
                ps.setString(10, "COMPLETED");
            } else {
                ps.setNull(8, java.sql.Types.TIMESTAMP);
                ps.setNull(9, java.sql.Types.INTEGER);
                ps.setString(10, "NO_REFUND");
            }
            ps.executeUpdate();
        }
    }

    private static void insertCancelLog(
            Connection con, Integer actorUserId, String ticketCode, BigDecimal refund) throws SQLException {
        String message = "Ticket " + ticketCode
                + " cancelled. MetroCard refund ₹" + refund.toPlainString()
                + ". Academic simulation, not a bank transfer.";
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO system_logs (user_id, event_type, message) VALUES (?, 'TICKET_CANCELLED', ?)")) {
            if (actorUserId == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, actorUserId);
            }
            ps.setString(2, message.length() > 500 ? message.substring(0, 500) : message);
            ps.executeUpdate();
        }
    }

    public BigDecimal[] refundLedger() throws SQLException {
        String sql = """
                SELECT
                  (SELECT COALESCE(SUM(amount), 0) FROM transactions
                        WHERE transaction_type = 'FARE_DEDUCTION') AS deductions,
                  (SELECT COALESCE(SUM(amount), 0) FROM transactions
                        WHERE transaction_type = 'REFUND') AS refunds,
                  (SELECT COALESCE(SUM(cancellation_charge), 0) FROM ticket_refunds) AS charges
                """;
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
            }
            BigDecimal deductions = rs.getBigDecimal("deductions");
            BigDecimal refunds = rs.getBigDecimal("refunds");
            BigDecimal charges = rs.getBigDecimal("charges");
            return new BigDecimal[] {deductions, refunds, charges, deductions.subtract(refunds)};
        }
    }

    public String consumeTicket(String ticketCode) throws SQLException {
        return admitAtGate(ticketCode, LocalDateTime.now(DateFormats.ZONE));
    }

    /**
     * Simulated entry gate. Marks the ticket USED and the journey IN_PROGRESS
     * in one transaction. Does not overwrite an existing started_at.
     */
    public String admitAtGate(String ticketCode, LocalDateTime now) throws SQLException {
        return gate(ticketCode, now, true);
    }

    /**
     * Simulated exit gate. Completes a journey that already has a start time.
     * Does not change the ticket status and does not invent a start time.
     */
    public String completeJourney(String ticketCode, LocalDateTime now) throws SQLException {
        return gate(ticketCode, now, false);
    }

    private String gate(String ticketCode, LocalDateTime now, boolean entry) throws SQLException {
        if (ticketCode == null || ticketCode.isBlank()) {
            return "Ticket not found.";
        }
        if (now == null) {
            throw new IllegalArgumentException("A clock instant is required.");
        }
        Timestamp stamp = Timestamp.valueOf(now);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                expireOverdue(con);
                JourneyLifecycle.Snapshot snapshot = lockGate(con, ticketCode.trim());
                JourneyLifecycle.Result decision = entry
                        ? JourneyLifecycle.admit(snapshot, now)
                        : JourneyLifecycle.exit(snapshot, now);
                if (decision.writeEntry()) {
                    int tickets = markTicketUsed(con, ticketCode.trim(), stamp);
                    int journeys = markJourneyStarted(con, ticketCode.trim(), stamp);
                    if (tickets != 1 || journeys != 1) {
                        con.rollback();
                        return "Admission was not saved. The ticket or journey changed.";
                    }
                } else if (decision.writeExit()) {
                    int journeys = markJourneyCompleted(con, ticketCode.trim(), stamp);
                    if (journeys != 1) {
                        con.rollback();
                        return "Exit was not saved. The journey changed.";
                    }
                }
                con.commit();
                return decision.message();
            } catch (SQLException | RuntimeException error) {
                con.rollback();
                throw error;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private static JourneyLifecycle.Snapshot lockGate(Connection con, String ticketCode)
            throws SQLException {
        String sql = """
                SELECT t.ticket_status, t.booked_at, t.expires_at, t.journey_id,
                       j.journey_status, j.started_at, j.completed_at
                FROM tickets t
                JOIN journeys j ON j.journey_id = t.journey_id
                WHERE t.ticket_code = ?
                FOR UPDATE
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ticketCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new JourneyLifecycle.Snapshot(
                            false, null, null, null, null, null, null);
                }
                return new JourneyLifecycle.Snapshot(
                        true,
                        rs.getString("ticket_status"),
                        rs.getString("journey_status"),
                        toLocal(rs.getTimestamp("booked_at")),
                        toLocal(rs.getTimestamp("expires_at")),
                        toLocal(rs.getTimestamp("started_at")),
                        toLocal(rs.getTimestamp("completed_at")));
            }
        }
    }

    private static int markTicketUsed(Connection con, String ticketCode, Timestamp now)
            throws SQLException {
        String sql = """
                UPDATE tickets
                SET ticket_status = 'USED'
                WHERE ticket_code = ?
                  AND ticket_status = 'BOOKED'
                  AND COALESCE(expires_at, TIMESTAMPADD(MINUTE, 150, booked_at)) > ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ticketCode);
            ps.setTimestamp(2, now);
            return ps.executeUpdate();
        }
    }

    private static int markJourneyStarted(Connection con, String ticketCode, Timestamp now)
            throws SQLException {
        String sql = """
                UPDATE journeys j
                JOIN tickets t ON t.journey_id = j.journey_id
                SET j.journey_status = 'IN_PROGRESS', j.started_at = ?
                WHERE t.ticket_code = ?
                  AND j.journey_status = 'PLANNED'
                  AND j.started_at IS NULL
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, now);
            ps.setString(2, ticketCode);
            return ps.executeUpdate();
        }
    }

    private static int markJourneyCompleted(Connection con, String ticketCode, Timestamp now)
            throws SQLException {
        String sql = """
                UPDATE journeys j
                JOIN tickets t ON t.journey_id = j.journey_id
                SET j.journey_status = 'COMPLETED', j.completed_at = ?
                WHERE t.ticket_code = ?
                  AND j.journey_status = 'IN_PROGRESS'
                  AND j.started_at IS NOT NULL
                  AND j.completed_at IS NULL
                  AND j.started_at <= ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, now);
            ps.setString(2, ticketCode);
            ps.setTimestamp(3, now);
            return ps.executeUpdate();
        }
    }

    private static LocalDateTime toLocal(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

// Fetch all bookings for the admin dashboard
public List<Ticket> getAllBookingsForAdmin() throws SQLException {

    String sql = """
            SELECT
                t.ticket_id,
                t.ticket_code,
                t.passenger_id,
                t.journey_id,
                t.fare,
                t.ticket_status,
                t.booked_at,
                t.expires_at,
                p.full_name,
                r.route_name,
                src.station_name AS source_station,
                dest.station_name AS destination_station
            FROM tickets t
            JOIN passengers p
                ON t.passenger_id = p.passenger_id
            JOIN journeys j
                ON t.journey_id = j.journey_id
            LEFT JOIN routes r
                ON j.route_id = r.route_id
            JOIN stations src
                ON j.source_station_id = src.station_id
            JOIN stations dest
                ON j.destination_station_id = dest.station_id
            ORDER BY t.booked_at DESC, t.ticket_id DESC
            """;

    List<Ticket> tickets = new ArrayList<>();

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        expireOverdue(con);
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tickets.add(mapTicket(rs));
            }
        }
    }

    return tickets;
}


// Fetch booking statistics for the admin dashboard
public String[] getBookingStatistics() throws SQLException {

    String sql = """
            SELECT
                COUNT(*) AS total_tickets,
                COALESCE(SUM(CASE
                    WHEN ticket_status = 'BOOKED' THEN 1
                    ELSE 0
                END), 0) AS booked_tickets,
                COALESCE(SUM(CASE
                    WHEN ticket_status = 'USED' THEN 1
                    ELSE 0
                END), 0) AS used_tickets,
                COALESCE(SUM(CASE
                    WHEN ticket_status = 'CANCELLED' THEN 1
                    ELSE 0
                END), 0) AS cancelled_tickets,
                COALESCE(SUM(CASE
                    WHEN ticket_status = 'EXPIRED' THEN 1
                    ELSE 0
                END), 0) AS expired_tickets,
                COALESCE(SUM(CASE
                    WHEN ticket_status IN ('BOOKED', 'USED') THEN fare
                    ELSE 0
                END), 0.00) AS revenue
            FROM tickets
            """;

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        if (rs.next()) {
            return new String[]{
                    String.valueOf(rs.getInt("total_tickets")),
                    String.valueOf(rs.getInt("booked_tickets")),
                    String.valueOf(rs.getInt("used_tickets")),
                    String.valueOf(rs.getInt("cancelled_tickets")),
                    rs.getBigDecimal("revenue").toPlainString(),
                    String.valueOf(rs.getInt("expired_tickets"))
            };
        }
    }

    return new String[]{"0", "0", "0", "0", "0.00", "0"};
}
public Ticket validateTicket(String ticketCode) throws SQLException {

    if (ticketCode == null || ticketCode.trim().isEmpty()) {
        throw new IllegalArgumentException("Ticket code cannot be empty.");
    }

    try (Connection con = DBConnection.getConnection()) {
        expireOverdue(con);
        return validateTicket(con, ticketCode.trim());
    }
}

    private Ticket validateTicket(Connection con, String ticketCode) throws SQLException {
        String sql = """
                SELECT
                    t.ticket_id,
                    t.ticket_code,
                    t.passenger_id,
                    t.journey_id,
                    t.fare,
                    t.ticket_status,
                    t.booked_at,
                    t.expires_at,
                    r.route_name,
                    src.station_name AS source_station,
                    dest.station_name AS destination_station
                FROM tickets t
                JOIN journeys j ON t.journey_id = j.journey_id
                JOIN routes r ON j.route_id = r.route_id
                JOIN stations src ON j.source_station_id = src.station_id
                JOIN stations dest ON j.destination_station_id = dest.station_id
                WHERE t.ticket_code = ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ticketCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return mapTicket(rs);
            }
        }
    }

    private static Ticket mapTicket(ResultSet rs) throws SQLException {
        Timestamp booked = rs.getTimestamp("booked_at");
        Timestamp expires = null;
        try {
            expires = rs.getTimestamp("expires_at");
        } catch (SQLException ignored) {
            expires = null;
        }
        LocalDateTime bookedAt = booked == null ? null : booked.toLocalDateTime();
        LocalDateTime expiresAt = expires == null ? null : expires.toLocalDateTime();
        return new Ticket(
                rs.getInt("ticket_id"),
                rs.getString("ticket_code"),
                rs.getInt("passenger_id"),
                rs.getInt("journey_id"),
                rs.getBigDecimal("fare"),
                rs.getString("ticket_status"),
                bookedAt,
                rs.getString("route_name"),
                rs.getString("source_station"),
                rs.getString("destination_station"),
                expiresAt);
    }
}
