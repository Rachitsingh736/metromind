package com.metromind.model;

import java.util.List;

public class Journey {

    private final Integer journeyId;
    private final Integer ownerPassengerId;
    private final int routeId;
    private final String routeName;
    private final String sourceStation;
    private final String destinationStation;
    private final double distance;
    private final int numberOfStops;

    public Journey(
            int routeId,
            String routeName,
            String sourceStation,
            String destinationStation,
            double distance,
            int numberOfStops) {

        this(null, null, routeId, routeName, sourceStation,
                destinationStation, distance, numberOfStops);
    }

    public Journey(
            String routeName,
            String sourceStation,
            String destinationStation,
            double distance,
            int numberOfStops) {

        this(0, routeName, sourceStation,
                destinationStation, distance, numberOfStops);
    }

    public Journey(
            Integer journeyId,
            Integer ownerPassengerId,
            int routeId,
            String routeName,
            String sourceStation,
            String destinationStation,
            double distance,
            int numberOfStops) {

        this.journeyId = journeyId;
        this.ownerPassengerId = ownerPassengerId;
        this.routeId = routeId;
        this.routeName = routeName;
        this.sourceStation = sourceStation;
        this.destinationStation = destinationStation;
        this.distance = distance;
        this.numberOfStops = numberOfStops;
    }

    public Integer getJourneyId() {
        return journeyId;
    }

    public Integer getOwnerPassengerId() {
        return ownerPassengerId;
    }

    public int getRouteId() {
        return routeId;
    }

    public String getRouteName() {
        return routeName;
    }

    public String getSourceStation() {
        return sourceStation;
    }

    public String getDestinationStation() {
        return destinationStation;
    }

    public double getDistance() {
        return distance;
    }

    public int getNumberOfStops() {
        return numberOfStops;
    }

    /**
     * Confirms this saved row belongs to the signed-in passenger.
     * Selection is by journey id, so direction and duplicate routes stay distinct.
     */
    public int requireJourneyId(int passengerId) {
        if (journeyId == null || journeyId <= 0) {
            throw new IllegalArgumentException(
                    "This journey has not been saved.");
        }
        if (ownerPassengerId == null || ownerPassengerId != passengerId) {
            throw new IllegalArgumentException(
                    "This journey belongs to another passenger.");
        }
        return journeyId;
    }

    public static Journey selectOwned(
            List<Journey> planned,
            int journeyId,
            int passengerId) {

        if (planned == null) {
            throw new IllegalArgumentException(
                    "No planned journeys are available.");
        }

        Journey match = null;
        for (Journey journey : planned) {
            if (journey.journeyId != null && journey.journeyId == journeyId) {
                if (match != null) {
                    throw new IllegalStateException(
                            "Duplicate journey id in the planned list.");
                }
                match = journey;
            }
        }

        if (match == null) {
            throw new IllegalArgumentException(
                    "No planned journey exists with this id.");
        }
        match.requireJourneyId(passengerId);
        return match;
    }

    @Override
    public String toString() {
        return "\n========== JOURNEY DETAILS =========="
                + "\nRoute: " + routeName
                + "\nFrom: " + sourceStation
                + "\nTo: " + destinationStation
                + "\nDistance: " + distance + " km"
                + "\nStops: " + numberOfStops
                + "\n=====================================";
    }
}
