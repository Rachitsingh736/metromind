package com.metromind.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.metromind.dao.JourneyDAO;
import com.metromind.dao.MetroNetworkDAO;
import com.metromind.network.DijkstraRoutePlanner;
import com.metromind.network.ItineraryDedupe;
import com.metromind.network.NetworkGraph;
import com.metromind.network.RoutePlanner;
import com.metromind.network.TravelItinerary;

public class JourneyPlanningService {

    private final JourneyDAO journeyDAO;
    private final MetroNetworkDAO networkDAO;

    public JourneyPlanningService() {
        this(new JourneyDAO(), new MetroNetworkDAO());
    }

    public JourneyPlanningService(JourneyDAO journeyDAO, MetroNetworkDAO networkDAO) {
        this.journeyDAO = journeyDAO;
        this.networkDAO = networkDAO;
    }

    public List<TravelItinerary> search(
            int sourceStationId,
            int destinationStationId,
            String preference) throws SQLException {

        NetworkGraph graph = networkDAO.loadGraph();
        DijkstraRoutePlanner.Mode preferred = parse(preference);
        Set<DijkstraRoutePlanner.Mode> modes = new LinkedHashSet<>();
        modes.add(preferred);
        modes.add(DijkstraRoutePlanner.Mode.MIN_INTERCHANGE);
        modes.add(DijkstraRoutePlanner.Mode.SHORTEST);
        modes.add(DijkstraRoutePlanner.Mode.FASTEST);
        List<TravelItinerary> found = new ArrayList<>();
        for (DijkstraRoutePlanner.Mode mode : modes) {
            RoutePlanner planner = new DijkstraRoutePlanner(mode);
            Optional<TravelItinerary> itinerary =
                    planner.plan(graph, sourceStationId, destinationStationId);
            itinerary.ifPresent(found::add);
        }
        return ItineraryDedupe.uniquePhysical(found);
    }

    /**
     * @deprecated Passenger search must not mix leftover compatibility rows.
     */
    @Deprecated
    public List<com.metromind.model.Journey> plan(
            int sourceStationId,
            int destinationStationId,
            String preference) throws SQLException {
        throw new UnsupportedOperationException(
                "Use search() for unique itineraries, then save().");
    }

    public int save(
            int passengerId,
            TravelItinerary itinerary,
            int sourceStationId,
            int destinationStationId) throws SQLException {

        if (itinerary == null) {
            throw new IllegalArgumentException("Select a journey option to continue.");
        }
        String routeName = "ITN-" + Integer.toUnsignedString(itinerary.signature().hashCode(), 16);
        int routeId = networkDAO.ensureCompatibilityRoute(
                routeName,
                itinerary.preference() == null ? "SHORTEST" : itinerary.preference(),
                itinerary.stationIds());
        return journeyDAO.createJourney(
                passengerId, routeId, sourceStationId, destinationStationId);
    }

    private static DijkstraRoutePlanner.Mode parse(String preference) {
        if (preference == null) {
            return DijkstraRoutePlanner.Mode.MIN_INTERCHANGE;
        }
        String value = preference.trim().toUpperCase();
        if (value.contains("STOP")) {
            return DijkstraRoutePlanner.Mode.SHORTEST;
        }
        if (value.contains("FAST")) {
            return DijkstraRoutePlanner.Mode.FASTEST;
        }
        if (value.contains("CHANGE") || value.contains("INTERCHANGE")) {
            return DijkstraRoutePlanner.Mode.MIN_INTERCHANGE;
        }
        try {
            return DijkstraRoutePlanner.Mode.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return DijkstraRoutePlanner.Mode.MIN_INTERCHANGE;
        }
    }
}
