package com.metromind.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

class DBConnectionConfigTest {

    @Test
    void acceptsAUrlWithoutEmbeddedCredentials() {
        assertDoesNotThrow(() -> DBConnection.validateConfiguration(
                "jdbc:mysql://localhost:3306/metromind",
                "metromind_app",
                "change-me"));
    }

    @Test
    void allowsAnExplicitEmptyPassword() {
        assertDoesNotThrow(() -> DBConnection.validateConfiguration(
                "jdbc:mysql://127.0.0.1:3306/metromind",
                "root",
                ""));
    }

    @Test
    void rejectsMissingValuesAndCredentialsInsideTheUrl() {
        SQLException missing = assertThrows(SQLException.class,
                () -> DBConnection.validateConfiguration(null, "app", "secret"));
        assertTrue(missing.getMessage().startsWith("Database configuration"));

        SQLException embedded = assertThrows(SQLException.class,
                () -> DBConnection.validateConfiguration(
                        "jdbc:mysql://app:secret@localhost:3306/metromind",
                        "app",
                        "secret"));
        assertTrue(embedded.getMessage().contains("must not contain credentials"));
    }

    @Test
    void rejectsAnUnrelatedCatalogIncludingSchemaDb() {
        SQLException other = assertThrows(SQLException.class,
                () -> DBConnection.validateConfiguration(
                        "jdbc:mysql://127.0.0.1:3306/DB",
                        "metromind_app",
                        "change-me"));
        assertTrue(other.getMessage().contains("metromind database"));
    }
}
