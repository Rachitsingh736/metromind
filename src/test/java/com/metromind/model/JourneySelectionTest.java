package com.metromind.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class JourneySelectionTest {

    private static final int PASSENGER_ID = 2;

    @Test
    void selectsForwardJourneyBySavedId() {
        Journey forward = planned(11, "Rajiv Chowk", "Kashmere Gate");
        Journey reverse = planned(12, "Kashmere Gate", "Rajiv Chowk");

        Journey selected = Journey.selectOwned(
                List.of(forward, reverse), 11, PASSENGER_ID);

        assertEquals(11, selected.requireJourneyId(PASSENGER_ID));
        assertEquals("Rajiv Chowk", selected.getSourceStation());
        assertEquals("Kashmere Gate", selected.getDestinationStation());
    }

    @Test
    void selectsReverseJourneyBySavedId() {
        Journey forward = planned(11, "Rajiv Chowk", "Kashmere Gate");
        Journey reverse = planned(12, "Kashmere Gate", "Rajiv Chowk");

        Journey selected = Journey.selectOwned(
                List.of(forward, reverse), 12, PASSENGER_ID);

        assertEquals(12, selected.getJourneyId());
        assertEquals("Kashmere Gate", selected.getSourceStation());
    }

    @Test
    void identicalRoutesStayDistinctByJourneyId() {
        Journey first = planned(21, "Patna Junction", "Boring Road");
        Journey second = planned(22, "Patna Junction", "Boring Road");

        Journey selected = Journey.selectOwned(
                List.of(first, second), 22, PASSENGER_ID);

        assertEquals(22, selected.getJourneyId());
        assertEquals(first.getSourceStation(), selected.getSourceStation());
        assertEquals(first.getDestinationStation(),
                selected.getDestinationStation());
    }

    @Test
    void rejectsJourneyOwnedByAnotherPassenger() {
        Journey journey = planned(30, "A", "B");

        assertThrows(IllegalArgumentException.class,
                () -> Journey.selectOwned(List.of(journey), 30, 99));
    }

    @Test
    void rejectsMissingJourneyId() {
        Journey unsaved = new Journey(1, "Red", "A", "B", 4.0, 2);

        assertThrows(IllegalArgumentException.class,
                () -> unsaved.requireJourneyId(PASSENGER_ID));
        assertThrows(IllegalArgumentException.class,
                () -> Journey.selectOwned(List.of(unsaved), 1, PASSENGER_ID));
    }

    private static Journey planned(int journeyId, String source, String destination) {
        return new Journey(
                journeyId,
                PASSENGER_ID,
                1,
                "Sample route",
                source,
                destination,
                4.0,
                2);
    }
}
