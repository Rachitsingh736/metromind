package com.metromind.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;

import org.junit.jupiter.api.Test;

class PassengerDashboardFxmlTest {

    @Test
    void rechargeIsASeparateRouteFromMetroCard() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/fxml/PassengerDashboard.fxml")) {
            assertNotNull(in);
            String xml = new String(in.readAllBytes());
            assertTrue(xml.contains("onAction=\"#handleMyMetroCard\""));
            assertTrue(xml.contains("onAction=\"#handleRecharge\""));
            assertTrue(xml.contains("onAction=\"#handleTrainStatus\""));
            assertTrue(xml.contains("onAction=\"#handleExploreMap\""));
            assertTrue(!xml.contains("onAction=\"#handleRecharge\"")
                    || xml.contains("fx:id=\"navRecharge\""));
            assertTrue(!xml.contains("onAction=\"#handleMyMetroCard\"")
                    || xml.contains("fx:id=\"navCard\""));
            int rechargeToCard = xml.indexOf("fx:id=\"navRecharge\"");
            String rechargeBlock = xml.substring(rechargeToCard, rechargeToCard + 160);
            assertTrue(rechargeBlock.contains("handleRecharge"));
            assertTrue(!rechargeBlock.contains("handleMyMetroCard"));
        }
    }
}
