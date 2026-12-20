package com.metromind.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.metromind.util.DBConnection;
import com.metromind.util.DateFormats;

/**
 * Opt-in MySQL tests for a disposable, seeded metromind catalog.
 * Each test creates its own passenger, card and trips. Ticket expiry may also
 * run across the catalog, so do not select a shared or personal database.
 */
@EnabledIfEnvironmentVariable(named = "METROMIND_MYSQL_TESTS", matches = "true")
class TicketRefundDaoTest {
    private int userId;
    private int passengerId;
    private int cardId;
    private int routeId;
    private int first;
    private int second;
    private final BigDecimal openingBalance = new BigDecimal("200.00");

    @BeforeEach
    void prepareDemoPassenger() throws Exception {
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("""
                    SELECT r.route_id, a.station_id, b.station_id
                    FROM routes r
                    JOIN route_stations a ON r.route_id = a.route_id AND a.stop_order = 1
                    JOIN route_stations b ON r.route_id = b.route_id AND b.stop_order = 2
                    WHERE r.route_name = 'Blue Line sample corridor'
                    """); ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next(), "Load the sample network in a disposable MySQL instance first.");
                routeId = rs.getInt(1);
                first = rs.getInt(2);
                second = rs.getInt(3);
            }
            String name = "mm_test_" + UUID.randomUUID().toString().replace("-", "");
            String password = "Test5" + UUID.randomUUID();
            var auth = new com.metromind.service.AuthService();
            assertTrue(auth.registerPassenger(name, password, "Test passenger", null, null, "REGULAR"));
            userId = auth.login(name, password).getUserId();
            passengerId = new UserDAO().getPassengerIdByUserId(userId);
            var cards = new MetroCardDAO();
            cardId = cards.issueCard(passengerId).getCardId();
            assertTrue(cards.recharge(cardId, passengerId, openingBalance));
        }
    }

    @AfterEach
    void removeOwnRows() throws SQLException {
        TicketDAO.failureBeforeCommit = null;
        if (userId == 0) return;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                remove(con, """
                        DELETE l FROM system_logs l JOIN tickets t
                            ON l.message LIKE CONCAT('Ticket ', t.ticket_code, ' %')
                        WHERE l.event_type = 'TICKET_CANCELLED' AND t.passenger_id = ?
                        """, passengerId);
                remove(con, "DELETE FROM ticket_refunds WHERE passenger_id = ?", passengerId);
                remove(con, "DELETE FROM transactions WHERE card_id = ?", cardId);
                remove(con, "DELETE FROM tickets WHERE passenger_id = ?", passengerId);
                remove(con, "DELETE FROM journeys WHERE passenger_id = ?", passengerId);
                remove(con, "DELETE FROM metro_cards WHERE passenger_id = ?", passengerId);
                remove(con, "DELETE FROM passengers WHERE user_id = ?", userId);
                remove(con, "DELETE FROM users WHERE user_id = ?", userId);
                con.commit();
            } catch (SQLException error) {
                con.rollback();
                throw error;
            }
        }
    }

    private static void remove(Connection con, String sql, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    @Test
    void consoleAndDesktopRetryShareASingleDebitAndGateLifecycle() throws Exception {
        int journey = new JourneyDAO().createJourney(passengerId, routeId, first, second);
        var dao = new TicketDAO();
        var fare = new BigDecimal("20.00");
        var console = dao.bookTicket(passengerId, journey, fare);
        var retry = dao.bookTicketWithMetroCard(passengerId, journey, cardId, fare);
        assertEquals(console.getTicketCode(), retry.getTicketCode());
        assertEquals(openingBalance.subtract(fare), balance());
        LocalDateTime entry = minutesAhead(1);
        assertTrue(dao.admitAtGate(console.getTicketCode(), entry).contains("IN_PROGRESS"));
        assertEquals("Already admitted.", dao.admitAtGate(console.getTicketCode(), entry));
        assertTrue(dao.completeJourney(console.getTicketCode(), entry.plusMinutes(5)).contains("COMPLETED"));
    }

    @Test
    void missingDebitRequiresReviewAndDoesNotCreditTheCard() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(2), minutesAhead(148), "BOOKED", false);
        var dao = new TicketDAO();
        assertFalse(dao.previewCancel(passengerId, ticket.code, minutesAgo(0)).cancellable());
        assertFalse(dao.cancelWithRefund(passengerId, ticket.code, minutesAgo(0),
                new BigDecimal("80.00"), userId).cancelled());
        assertEquals("BOOKED", status(ticket.ticketId));
        assertEquals(openingBalance, balance());
        assertEquals(0, refundTransactions(ticket.ticketId));
    }

    @Test
    void paidBookingAndCancellationHaveMatchingLedgerAmounts() throws Exception {
        int journey = new JourneyDAO().createJourney(passengerId, routeId, first, second);
        var dao = new TicketDAO();
        var fare = new BigDecimal("20.00");
        var ticket = dao.bookTicketWithMetroCard(passengerId, journey, cardId, fare);
        var preview = dao.previewCancel(passengerId, ticket.getTicketCode(), minutesAgo(0));
        assertEquals(new BigDecimal("16.00"), preview.refund());
        assertTrue(dao.cancelWithRefund(passengerId, ticket.getTicketCode(), minutesAgo(0),
                preview.refund(), userId).cancelled());
        assertEquals(new BigDecimal("196.00"), balance());
        var history = new MetroCardDAO().listTransactions(cardId);
        assertEquals(3, history.size());
        assertTrue(history.stream().anyMatch(row -> row.type().equals("RECHARGE") && row.ticketId() == null));
        assertEquals(2, history.stream().filter(row -> Integer.valueOf(ticket.getTicketId()).equals(row.ticketId())).count());
        assertEquals(1, refundTransactions(ticket.getTicketId()));
    }

    @Test
    void cancelInsideTheWindowCreditsEightyPercentOnce() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(0), minutesAhead(150), "BOOKED");
        TicketDAO dao = new TicketDAO();
        TicketDAO.RefundOutcome first = dao.cancelWithRefund(
                passengerId, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                new BigDecimal("80.00"), null);
        TicketDAO.RefundOutcome second = dao.cancelWithRefund(
                passengerId, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                new BigDecimal("80.00"), null);

        assertTrue(first.cancelled());
        assertEquals(new BigDecimal("80.00"), first.refund());
        assertFalse(second.cancelled());
        assertEquals("CANCELLED", status(ticket.ticketId));
        assertEquals(1, refundTransactions(ticket.ticketId));
        assertEquals(0, openingBalance.add(new BigDecimal("80.00")).compareTo(balance()));
    }

    @Test
    void twoSimultaneousCancelsCreateOneRefund() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(10), minutesAhead(140), "BOOKED");
        TicketDAO dao = new TicketDAO();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<TicketDAO.RefundOutcome>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return dao.cancelWithRefund(
                            passengerId, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                            new BigDecimal("80.00"), null);
                }));
            }
            start.countDown();
            int credits = 0;
            for (Future<TicketDAO.RefundOutcome> result : results) {
                if (result.get().cancelled()) {
                    credits++;
                }
            }
            assertEquals(1, credits);
            assertEquals(1, refundTransactions(ticket.ticketId));
            assertEquals(0, openingBalance.add(new BigDecimal("80.00")).compareTo(balance()));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void databaseFailureRollsBackTheTicketAndBalance() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(1), minutesAhead(149), "BOOKED");
        TicketDAO.failureBeforeCommit = new SQLException("Injected refund failure");
        SQLException failure = assertThrows(SQLException.class, () -> new TicketDAO().cancelWithRefund(
                passengerId, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                new BigDecimal("80.00"), null));
        assertEquals("Injected refund failure", failure.getMessage());
        assertEquals("BOOKED", status(ticket.ticketId));
        assertEquals(0, refundTransactions(ticket.ticketId));
        assertEquals(0, openingBalance.compareTo(balance()));
    }

    @Test
    void anotherPassengerCannotCancel() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(1), minutesAhead(149), "BOOKED");
        int stranger = passengerId == 1 ? 2 : 1;
        TicketDAO.RefundOutcome outcome = new TicketDAO().cancelWithRefund(
                stranger, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                new BigDecimal("80.00"), null);
        assertFalse(outcome.cancelled());
        assertTrue(outcome.message().contains("another passenger"));
        assertEquals("BOOKED", status(ticket.ticketId));
        assertEquals(0, openingBalance.compareTo(balance()));
    }

    @Test
    void usedExpiredAndCancelledTicketsAreRejected() throws Exception {
        TicketDAO dao = new TicketDAO();
        LocalDateTime now = LocalDateTime.now(DateFormats.ZONE);
        Fixture used = insertTicket(minutesAgo(5), minutesAhead(145), "USED");
        assertFalse(dao.cancelWithRefund(passengerId, used.code, now, new BigDecimal("80.00"), null).cancelled());
        assertEquals("USED", status(used.ticketId));

        Fixture cancelled = insertTicket(minutesAgo(5), minutesAhead(145), "CANCELLED");
        assertFalse(dao.cancelWithRefund(
                passengerId, cancelled.code, now, new BigDecimal("80.00"), null).cancelled());
        assertEquals("CANCELLED", status(cancelled.ticketId));

        Fixture expired = insertTicket(minutesAgo(160), minutesAgo(10), "BOOKED");
        assertFalse(dao.cancelWithRefund(
                passengerId, expired.code, now, BigDecimal.ZERO.setScale(2), null).cancelled());
        assertEquals("EXPIRED", status(expired.ticketId));
        assertEquals(0, openingBalance.compareTo(balance()));
    }

    @Test
    void afterThirtyMinutesCancelsWithNoCredit() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(31), minutesAhead(119), "BOOKED");
        TicketDAO.RefundOutcome outcome = new TicketDAO().cancelWithRefund(
                passengerId, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                BigDecimal.ZERO.setScale(2), null);
        assertTrue(outcome.cancelled());
        assertEquals(0, BigDecimal.ZERO.compareTo(outcome.refund()));
        assertEquals(0, refundTransactions(ticket.ticketId));
        assertEquals("NO_REFUND", refundStatus(ticket.ticketId));
        assertEquals(0, openingBalance.compareTo(balance()));
    }

    @Test
    void committedRefundIsVisibleOnANewConnection() throws Exception {
        Fixture ticket = insertTicket(minutesAgo(0), minutesAhead(150), "BOOKED");
        TicketDAO.RefundOutcome outcome = new TicketDAO().cancelWithRefund(
                passengerId, ticket.code, LocalDateTime.now(DateFormats.ZONE),
                new BigDecimal("80.00"), null);
        assertTrue(outcome.cancelled());
        try (Connection fresh = DBConnection.getConnection()) {
            assertEquals(0, openingBalance.add(new BigDecimal("80.00")).compareTo(balance(fresh)));
            assertEquals(1, refundTransactions(fresh, ticket.ticketId));
            assertEquals("CANCELLED", status(fresh, ticket.ticketId));
        }
    }

    private Fixture insertTicket(LocalDateTime bookedAt, LocalDateTime expiresAt, String status)
            throws SQLException {
        return insertTicket(bookedAt, expiresAt, status, true);
    }

    private Fixture insertTicket(LocalDateTime bookedAt, LocalDateTime expiresAt, String status,
            boolean paid) throws SQLException {
        String code = "MM-RTEST" + Long.toString(System.nanoTime(), 36).toUpperCase();
        int journeyId = new JourneyDAO().createJourney(passengerId, routeId, first, second);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int ticketId;
                try (PreparedStatement ticket = con.prepareStatement(
                        """
                        INSERT INTO tickets
                            (ticket_code, passenger_id, journey_id, fare, ticket_status, booked_at, expires_at)
                        VALUES (?, ?, ?, 100.00, ?, ?, ?)
                        """,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ticket.setString(1, code);
                    ticket.setInt(2, passengerId);
                    ticket.setInt(3, journeyId);
                    ticket.setString(4, status);
                    ticket.setTimestamp(5, Timestamp.valueOf(bookedAt));
                    ticket.setTimestamp(6, Timestamp.valueOf(expiresAt));
                    ticket.executeUpdate();
                    try (ResultSet keys = ticket.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Ticket id was not generated.");
                        }
                        ticketId = keys.getInt(1);
                    }
                }
                if (paid) {
                    // This synthetic historical fare was collected before the opening balance.
                    try (PreparedStatement ps = con.prepareStatement("""
                            INSERT INTO transactions (card_id, ticket_id, transaction_type, amount)
                            VALUES (?, ?, 'FARE_DEDUCTION', 100.00)
                            """)) {
                        ps.setInt(1, cardId);
                        ps.setInt(2, ticketId);
                        ps.executeUpdate();
                    }
                }
                con.commit();
                return new Fixture(journeyId, ticketId, code);
            } catch (SQLException error) {
                con.rollback();
                throw error;
            }
        }
    }

    private BigDecimal balance() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return balance(con);
        }
    }

    private BigDecimal balance(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT balance FROM metro_cards WHERE card_id = ?")) {
            ps.setInt(1, cardId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("MetroCard disappeared during the refund test.");
                }
                return rs.getBigDecimal(1);
            }
        }
    }

    private String status(int ticketId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return status(con, ticketId);
        }
    }

    private String status(Connection con, int ticketId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT ticket_status FROM tickets WHERE ticket_id = ?")) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private int refundTransactions(int ticketId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return refundTransactions(con, ticketId);
        }
    }

    private int refundTransactions(Connection con, int ticketId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                """
                SELECT COUNT(*) FROM transactions
                WHERE ticket_id = ? AND transaction_type = 'REFUND'
                """)) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private String refundStatus(int ticketId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT refund_status FROM ticket_refunds WHERE ticket_id = ?")) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static LocalDateTime minutesAgo(int minutes) {
        return LocalDateTime.now(DateFormats.ZONE).minusMinutes(minutes);
    }

    private static LocalDateTime minutesAhead(int minutes) {
        return LocalDateTime.now(DateFormats.ZONE).plusMinutes(minutes);
    }

    private record Fixture(int journeyId, int ticketId, String code) {
    }
}
