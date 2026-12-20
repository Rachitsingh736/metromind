package com.metromind.dao;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class TicketDaoSqlContractTest {

    @Test
    void ticketDaoUsesBookedAtNotBookingTime() throws Exception {
        Path path = Path.of("src/main/java/com/metromind/dao/TicketDAO.java");
        String source = Files.readString(path);
        assertFalse(source.contains("booking_time"),
                "tickets.booked_at is the live column; booking_time must not be queried");
        assertTrue(source.contains("booked_at"));
        assertTrue(source.contains("started_at"));
        assertTrue(source.contains("completed_at"));
        assertTrue(source.contains("FOR UPDATE"));
        assertTrue(source.contains("setAutoCommit(false)"));
        assertTrue(source.contains("'REFUND'"));
        assertTrue(source.contains("ticket_refunds"));
        assertTrue(source.contains("con.rollback()"));
    }
}
