package com.metromind.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import org.junit.jupiter.api.Test;

class AdminDashboardFxmlTest {

    @Test
    void adminShellDeclaresExistingHandlersAndOverview() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/fxml/AdminDashboard.fxml")) {
            assertNotNull(in);
            String xml = new String(in.readAllBytes());
            assertTrue(xml.contains("fx:controller=\"com.metromind.controller.AdminDashboardController\""));
            assertTrue(xml.contains("fx:id=\"moduleHost\""));
            assertTrue(xml.contains("onAction=\"#handleStations\""));
            assertTrue(xml.contains("onAction=\"#handleRoutes\""));
            assertTrue(xml.contains("onAction=\"#handleRouteStations\""));
            assertTrue(xml.contains("onAction=\"#handleTrains\""));
            assertTrue(xml.contains("onAction=\"#handleMetroSimulation\""));
            assertTrue(xml.contains("onAction=\"#handleTrainMonitor\""));
            assertTrue(xml.contains("onAction=\"#handleMetroLines\""));
            assertTrue(xml.contains("onAction=\"#handleNetworkMap\""));
            assertTrue(xml.contains("onAction=\"#handleTimetables\""));
            assertTrue(xml.contains("fx:id=\"kpiRecharge\""));
            assertTrue(xml.contains("onAction=\"#handleBookings\""));
            assertTrue(xml.contains("onAction=\"#handleValidateTicket\""));
            assertTrue(xml.contains("onAction=\"#handleStatistics\""));
            assertTrue(xml.contains("onAction=\"#handleLogout\""));
            assertTrue(xml.contains("fx:id=\"kpiStations\""));
            assertTrue(xml.contains("fx:id=\"adminRoot\""));
            assertTrue(!xml.contains("stylesheets="));
        }
        assertNotNull(getClass().getResource("/css/admin.css"));
    }
}
