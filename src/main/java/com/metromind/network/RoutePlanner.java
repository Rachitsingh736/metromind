package com.metromind.network;

import java.util.List;
import java.util.Optional;

public interface RoutePlanner {

    String preference();

    Optional<TravelItinerary> plan(
            NetworkGraph graph,
            int sourceStationId,
            int destinationStationId);
}
