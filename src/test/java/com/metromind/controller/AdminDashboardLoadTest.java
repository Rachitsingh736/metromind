package com.metromind.controller;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.metromind.MetroMindApp;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

class AdminDashboardLoadTest {

    @Test
    void adminDashboardFxmlLoadsOnTheJavaFxThread() throws Exception {
        startToolkit();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                URL fxml = MetroMindApp.class.getResource("/fxml/AdminDashboard.fxml");
                URL css = MetroMindApp.class.getResource("/css/admin.css");
                if (fxml == null) {
                    throw new IllegalStateException("Missing /fxml/AdminDashboard.fxml on classpath");
                }
                if (css == null) {
                    throw new IllegalStateException("Missing /css/admin.css on classpath");
                }
                FXMLLoader loader = new FXMLLoader(fxml);
                Parent root = loader.load();
                if (root == null) {
                    throw new IllegalStateException("FXMLLoader returned null root");
                }
                if (!(loader.getController() instanceof AdminDashboardController)) {
                    throw new IllegalStateException("Unexpected controller: "
                            + loader.getController());
                }
            } catch (Throwable thrown) {
                error.set(thrown);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS), "JavaFX load timed out");
        Throwable thrown = error.get();
        if (thrown != null) {
            StringWriter buffer = new StringWriter();
            thrown.printStackTrace(new PrintWriter(buffer));
            fail(buffer.toString());
        }
        assertNull(thrown);
    }

    private static synchronized void startToolkit() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown();
        }
        assertTrue(started.await(15, TimeUnit.SECONDS), "JavaFX toolkit did not start");
    }
}
