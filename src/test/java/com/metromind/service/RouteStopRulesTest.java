package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RouteStopRulesTest {

    @Test
    void acceptsAStopBetweenItsNeighbours() {
        assertDoesNotThrow(() ->
                RouteStopRules.validate(2, 3.5, 1.0, 6.0));
    }

    @Test
    void rejectsNegativeDistanceAndNonPositiveStopOrder() {
        assertThrows(IllegalArgumentException.class,
                () -> RouteStopRules.validate(0, 1.0, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> RouteStopRules.validate(1, -0.1, null, null));
    }

    @Test
    void rejectsADistanceThatBreaksRouteOrder() {
        assertThrows(IllegalArgumentException.class,
                () -> RouteStopRules.validate(2, 0.5, 2.0, null));
        assertThrows(IllegalArgumentException.class,
                () -> RouteStopRules.validate(2, 9.0, null, 4.0));
    }
}
