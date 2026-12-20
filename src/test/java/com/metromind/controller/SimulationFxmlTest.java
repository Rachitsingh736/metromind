package com.metromind.controller;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.net.URL;

import org.junit.jupiter.api.Test;

class SimulationFxmlTest {

    @Test
    void simulationResourcesAreOnTheClasspath() {
        URL fxml = getClass().getResource("/fxml/Simulation.fxml");
        URL css = getClass().getResource("/css/simulation.css");
        assertNotNull(fxml, "Simulation.fxml must be packaged");
        assertNotNull(css, "simulation.css must be packaged");
    }

    @Test
    void fxmlDeclaresTheSimulationController() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/fxml/Simulation.fxml")) {
            assertNotNull(in);
            String xml = new String(in.readAllBytes());
            assertTrue(xml.contains(
                    "fx:controller=\"com.metromind.controller.SimulationController\""));
            assertTrue(xml.contains("fx:id=\"startButton\""));
            assertTrue(xml.contains("fx:id=\"pauseButton\""));
            assertTrue(xml.contains("fx:id=\"resumeButton\""));
            assertTrue(xml.contains("fx:id=\"stopButton\""));
            assertTrue(xml.contains("fx:id=\"nextButton\""));
            assertTrue(xml.contains("fx:id=\"progressBox\""));
        }
    }
}
