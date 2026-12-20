package com.metromind.dao;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class RefundScriptTest {

    @Test
    void reconciliationScriptDoesNotWriteAndDoesNotGuess() throws Exception {
        String sql = Files.readString(Path.of("db/scripts/refund_reconciliation.sql"))
                .replaceAll("(?m)--.*$", "")
                .toUpperCase();
        assertTrue(sql.contains("MANUAL_REVIEW"));
        assertFalse(sql.contains("INSERT"));
        assertFalse(sql.contains("UPDATE"));
        assertFalse(sql.contains("DELETE"));
        assertFalse(sql.contains("DROP"));
    }

    @Test
    void refundMigrationIsAdditive() throws Exception {
        String sql = Files.readString(Path.of("db/migrations/005_ticket_refunds.sql")).toUpperCase();
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS TICKET_REFUNDS"));
        assertTrue(sql.contains("UNIQUE KEY"));
        assertFalse(sql.contains("DROP TABLE"));
        assertFalse(sql.contains("TRUNCATE"));
    }
}
