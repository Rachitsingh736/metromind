package com.metromind.util;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sanitized FXML load diagnostics. Never prints passwords or JDBC credentials.
 */
public final class FxmlLoadErrors {

    private FxmlLoadErrors() {
    }

    public static URL requireResource(Class<?> owner, String classpathLocation) {
        URL url = owner.getResource(classpathLocation);
        if (url == null) {
            throw new IllegalStateException(
                    "Missing classpath resource " + classpathLocation);
        }
        return url;
    }

    public static String userMessage(Throwable error) {
        String chain = chain(error);
        if (chain.contains("/css/") || chain.toLowerCase(Locale.ROOT).contains("stylesheet")) {
            return "Dashboard style resource could not be loaded.";
        }
        if (chain.contains(".fxml")) {
            return "Dashboard layout could not be loaded.";
        }
        return "Unable to open dashboard.";
    }

    public static String chain(Throwable error) {
        List<String> parts = new ArrayList<>();
        Throwable current = error;
        int depth = 0;
        while (current != null && depth < 8) {
            String type = current.getClass().getSimpleName();
            String message = sanitize(current.getMessage());
            parts.add(message == null || message.isBlank() ? type : type + ": " + message);
            current = current.getCause();
            depth++;
        }
        return String.join(" <- ", parts);
    }

    public static void log(Throwable error) {
        System.err.println("MetroMind dashboard load failed: " + chain(error));
    }

    static String sanitize(String message) {
        if (message == null) {
            return null;
        }
        String cleaned = message.replaceAll("(?i)password=[^;&\\s]*", "password=***");
        cleaned = cleaned.replaceAll("(?i)METROMIND_DB_PASSWORD", "METROMIND_DB_PASSWORD");
        if (cleaned.toLowerCase(Locale.ROOT).contains("password=")
                && !cleaned.contains("password=***")) {
            return "Hidden: message contained a credential.";
        }
        return cleaned;
    }
}
