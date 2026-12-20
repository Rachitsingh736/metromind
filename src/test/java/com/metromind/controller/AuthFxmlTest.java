package com.metromind.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import org.junit.jupiter.api.Test;

class AuthFxmlTest {

    @Test
    void loginScreenDeclaresRegistrationAndBranding() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/fxml/Login.fxml")) {
            assertNotNull(in);
            String xml = new String(in.readAllBytes());
            assertTrue(xml.contains("fx:controller=\"com.metromind.controller.LoginController\""));
            assertTrue(xml.contains("Passenger Registration"));
            assertTrue(xml.contains("Intelligent Metro Management"));
            assertTrue(xml.contains("handleOpenRegistration"));
            assertTrue(xml.contains("fx:id=\"togglePasswordButton\""));
            assertTrue(xml.contains("fx:id=\"visiblePasswordField\""));
            assertTrue(xml.contains("password-eye"));
            assertTrue(!xml.contains("text=\"Show\""));
            assertTrue(!xml.toLowerCase().contains("forgot password"));
        }
        assertNotNull(getClass().getResource("/css/auth.css"));
    }

    @Test
    void registrationScreenDeclaresPassengerFields() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/fxml/Register.fxml")) {
            assertNotNull(in);
            String xml = new String(in.readAllBytes());
            assertTrue(xml.contains("fx:controller=\"com.metromind.controller.RegisterController\""));
            assertTrue(xml.contains("fx:id=\"fullNameField\""));
            assertTrue(xml.contains("fx:id=\"passengerTypeBox\""));
            assertTrue(xml.contains("fx:id=\"confirmField\""));
            assertTrue(xml.contains("Back to Login"));
        }
    }
}
