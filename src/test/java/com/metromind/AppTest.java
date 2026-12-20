package com.metromind;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/**
 * JUnit 5 replacement for the old junit.framework archetype stub.
 * This check does not open JavaFX or connect to MySQL.
 */
class AppTest {

    @Test
    void legacyEntryPointClassIsOnTheClasspath() throws Exception {
        assertNotNull(Class.forName("com.metromind.App"));
    }
}
