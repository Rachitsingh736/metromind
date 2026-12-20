package com.metromind.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.metromind.dao.JourneyDAO.Station;

import javafx.application.Platform;
import javafx.scene.control.ComboBox;

class StationSearchTest {

    private static final Map<Integer, List<String>> LINES = Map.of(
            14, List.of("Blue Line"),
            15, List.of("Magenta Line", "Blue Line"),
            16, List.of("Magenta Line"));

    @Test
    void matchesPartialAndCaseInsensitiveNames() {
        Station noida = station(14, "NS18", "Noida Sector 18");
        Station garden = station(15, "BTGD", "Botanical Garden");
        assertTrue(StationSearch.matches(noida, "noida", LINES));
        assertTrue(StationSearch.matches(garden, "BOTANICAL", LINES));
        assertTrue(StationSearch.matches(garden, "magenta", LINES));
        assertFalse(StationSearch.matches(noida, "kalkaji", LINES));
    }

    @Test
    void labelShowsEveryLineOnceAndExactLookupDoesNotKeepAStaleId() {
        Station garden = station(15, "BTGD", "Botanical Garden");
        assertEquals("Botanical Garden · Blue Line / Magenta Line",
                StationSearch.label(garden, LINES));
        List<Station> stations = List.of(
                station(14, "NS18", "Noida Sector 18"),
                garden,
                station(16, "NS18B", "Noida Sector 18"));
        assertEquals(14, StationSearch.findExact(
                stations, "Noida Sector 18 · Blue Line", LINES).getStationId());
        assertNull(StationSearch.findExact(stations, "Noida Sector 18", LINES));
        assertNull(StationSearch.findExact(stations, "nowhere", LINES));
        assertNull(StationSearch.findExact(stations, "  ", LINES));
    }

    @Test
    void selectionCommitsTheStationAndANewQueryClearsIt() throws Exception {
        startToolkit();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                List<Station> stations = List.of(
                        station(14, "NS18", "Noida Sector 18"),
                        station(15, "BTGD", "Botanical Garden"),
                        station(90, "TRHL", "Trial Halt"));
                ComboBox<Station> source = StationSearch.searchable(
                        stations, LINES, "From — Search source station");
                ComboBox<Station> destination = StationSearch.searchable(
                        stations, LINES, "To — Search destination station");
                Station noida = stations.get(0);
                Station garden = stations.get(1);
                source.setValue(noida);
                assertEquals(14, source.getValue().getStationId());
                assertEquals("Noida Sector 18 · Blue Line", source.getEditor().getText());
                source.getEditor().setText("botan");
                assertNull(source.getValue());
                source.setValue(noida);
                destination.setValue(garden);
                Station from = source.getValue();
                Station to = destination.getValue();
                source.setValue(to);
                destination.setValue(from);
                assertEquals(15, source.getValue().getStationId());
                assertEquals(14, destination.getValue().getStationId());
                assertEquals("Botanical Garden · Blue Line / Magenta Line",
                        source.getEditor().getText());
                source.getEditor().clear();
                assertNull(source.getValue());
                destination.setValue(stations.get(2));
                assertEquals(90, destination.getValue().getStationId());
                assertEquals("Trial Halt", destination.getEditor().getText());
            } catch (Throwable thrown) {
                error.set(thrown);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    private static Station station(int id, String code, String name) {
        return new Station(id, code, name, "Delhi", "OPERATIONAL");
    }

    private static synchronized void startToolkit() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown();
        }
        assertTrue(started.await(15, TimeUnit.SECONDS));
    }
}
