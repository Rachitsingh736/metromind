package com.metromind.network;

public record LineStop(
        int stationId,
        String stationName,
        String stationCode,
        String stationStatus,
        int stopOrder,
        int travelSecondsFromPrevious,
        int dwellSeconds,
        String lineCode,
        String lineName,
        String displayColor,
        String stopStatus) {
}
