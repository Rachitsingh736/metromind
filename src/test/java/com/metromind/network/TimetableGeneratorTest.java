package com.metromind.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

class TimetableGeneratorTest {

    @Test
    void blueDemoHeadwayMatchesDocumentedSample() {
        List<TimetableGenerator.StopTime> times = new TimetableGenerator().generate(
                List.of("Yamuna Bank", "Akshardham", "Mayur Vihar Phase 1"),
                LocalTime.of(8, 0),
                150,
                30);
        assertNull(times.get(0).arrival());
        assertEquals(LocalTime.of(8, 0), times.get(0).departure());
        assertEquals(LocalTime.of(8, 2, 30), times.get(1).arrival());
        assertEquals(LocalTime.of(8, 3), times.get(1).departure());
        assertEquals(LocalTime.of(8, 5, 30), times.get(2).arrival());
        assertNull(times.get(2).departure());
        assertTrueTerminal(times.get(2));
    }

    @Test
    void reverseUsesTheSameSegmentTravelTimes() {
        List<LineStop> stops = List.of(
                new LineStop(1, "A", "A", "OPERATIONAL", 1, 0, 30, "BLUE", "Blue Line", "#00f", "OPERATIONAL"),
                new LineStop(2, "B", "B", "OPERATIONAL", 2, 90, 30, "BLUE", "Blue Line", "#00f", "OPERATIONAL"),
                new LineStop(3, "C", "C", "OPERATIONAL", 3, 120, 30, "BLUE", "Blue Line", "#00f", "OPERATIONAL"));
        List<TimetableGenerator.StopTime> reverse = new TimetableGenerator()
                .generateFromStops(stops, LocalTime.of(8, 0), true);
        assertEquals("C", reverse.get(0).stationName());
        assertEquals(LocalTime.of(8, 2), reverse.get(1).arrival());
        assertEquals("A", reverse.get(2).stationName());
        assertEquals(LocalTime.of(8, 4), reverse.get(2).arrival());
    }

    private static void assertTrueTerminal(TimetableGenerator.StopTime stop) {
        org.junit.jupiter.api.Assertions.assertTrue(stop.terminal());
    }
}
