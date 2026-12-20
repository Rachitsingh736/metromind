package com.metromind.model;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOverview(
        int totalStations,
        int operationalStations,
        int totalRoutes,
        int physicalLines,
        int runningTrains,
        int registeredPassengers,
        int ticketsToday,
        int bookedTickets,
        BigDecimal ticketFareTotal,
        BigDecimal cardFareCollected,
        BigDecimal metroCardRechargeTotal,
        int openMaintenance,
        int activeEmergencies,
        List<String> recentTickets,
        List<String> trainStatuses) {

    public static DashboardOverview empty() {
        return new DashboardOverview(
                0, 0, 0, 0, 0, 0, 0, 0,
                BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2),
                0, 0,
                List.of(),
                List.of());
    }
}
