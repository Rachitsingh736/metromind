package com.metromind.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class DashboardOverviewTest {

    @Test
    void emptyOverviewIsZeroNotFabricated() {
        DashboardOverview overview = DashboardOverview.empty();
        assertEquals(0, overview.totalStations());
        assertEquals(0, overview.registeredPassengers());
        assertEquals(new BigDecimal("0.00"), overview.ticketFareTotal());
        assertEquals(new BigDecimal("0.00"), overview.cardFareCollected());
        assertEquals(new BigDecimal("0.00"), overview.metroCardRechargeTotal());
        assertTrue(overview.recentTickets().isEmpty());
        assertTrue(overview.trainStatuses().isEmpty());
    }
}
