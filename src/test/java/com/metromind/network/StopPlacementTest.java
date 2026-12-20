package com.metromind.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StopPlacementTest {

    @Test
    void placesAtBeginningEndAndBetweenNeighbours() {
        assertEquals(1, StopPlacement.targetOrder("BEGINNING", 0, 12));
        assertEquals(13, StopPlacement.targetOrder("END", 0, 12));
        assertEquals(13, StopPlacement.targetOrder("AFTER", 12, 12));
        assertEquals(12, StopPlacement.targetOrder("BEFORE", 12, 12));
    }

    @Test
    void rejectsANeighbourThatIsNotOnTheLine() {
        assertThrows(IllegalArgumentException.class,
                () -> StopPlacement.targetOrder("AFTER", 0, 4));
    }
}
