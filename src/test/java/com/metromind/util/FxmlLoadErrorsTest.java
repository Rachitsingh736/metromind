package com.metromind.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.metromind.MetroMindApp;

class FxmlLoadErrorsTest {

    @Test
    void requireResourceRejectsMissingClasspathFiles() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> FxmlLoadErrors.requireResource(
                        MetroMindApp.class, "/css/does-not-exist.css"));
        assertTrue(error.getMessage().contains("does-not-exist.css"));
        FxmlLoadErrors.requireResource(MetroMindApp.class, "/fxml/AdminDashboard.fxml");
        FxmlLoadErrors.requireResource(MetroMindApp.class, "/css/admin.css");
    }

    @Test
    void sanitizesCredentialLikeMessages() {
        IOException nested = new IOException("stylesheet @../css/admin.css");
        IOException load = new IOException("/fxml/AdminDashboard.fxml", nested);
        assertTrue(FxmlLoadErrors.chain(load).contains("AdminDashboard.fxml"));
        assertEquals("Dashboard style resource could not be loaded.",
                FxmlLoadErrors.userMessage(load));
        assertEquals("Dashboard layout could not be loaded.",
                FxmlLoadErrors.userMessage(new IOException("/fxml/AdminDashboard.fxml")));
        assertFalse(FxmlLoadErrors.sanitize("password=secret-value").contains("secret-value"));
    }
}
