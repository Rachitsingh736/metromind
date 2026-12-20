package com.metromind.ui;

import java.util.List;
import java.util.function.Consumer;

import com.metromind.network.ItineraryPresenter;
import com.metromind.network.TravelItinerary;
import com.metromind.service.FareService;
import com.metromind.util.AdminDisplay;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Compact itinerary cards. Height follows the number of distinct routes.
 */
public final class JourneyResultCards extends VBox {

    private TravelItinerary selected;
    private Consumer<TravelItinerary> onSelect = itinerary -> {
    };
    private Runnable onDetails = () -> {
    };
    private Runnable onMap = () -> {
    };

    public JourneyResultCards() {
        setSpacing(8);
        showEmpty("Search for a station pair to see journeys.");
    }

    public void setHandlers(
            Consumer<TravelItinerary> onSelect,
            Runnable onDetails,
            Runnable onMap) {
        this.onSelect = onSelect;
        this.onDetails = onDetails;
        this.onMap = onMap;
    }

    public TravelItinerary selected() {
        return selected;
    }

    public void showEmpty(String message) {
        selected = null;
        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add("empty-body");
        getChildren().setAll(label);
        setMinHeight(USE_COMPUTED_SIZE);
        setPrefHeight(USE_COMPUTED_SIZE);
        setMaxHeight(USE_COMPUTED_SIZE);
    }

    public void show(List<TravelItinerary> found) {
        selected = null;
        if (found == null || found.isEmpty()) {
            showEmpty("No connected journey is currently available between these stations.");
            return;
        }
        getChildren().clear();
        for (int i = 0; i < found.size(); i++) {
            getChildren().add(card(found.get(i), i == 0));
        }
        select(found.get(0));
    }

    public void select(TravelItinerary itinerary) {
        selected = itinerary;
        getChildren().forEach(node -> {
            boolean match = node.getUserData() == itinerary;
            node.getStyleClass().remove("journey-card-selected");
            if (match && !node.getStyleClass().contains("journey-card-selected")) {
                node.getStyleClass().add("journey-card-selected");
            }
        });
        onSelect.accept(itinerary);
    }

    private VBox card(TravelItinerary itinerary, boolean recommended) {
        String fare;
        try {
            fare = AdminDisplay.rupees(new FareService().calculateFare(itinerary.academicKm()));
        } catch (IllegalArgumentException error) {
            fare = "—";
        }
        String kicker = recommended
                ? "RECOMMENDED — " + itinerary.friendlyPreference()
                : "ALTERNATIVE — " + itinerary.friendlyPreference();
        Label badge = new Label(kicker);
        badge.getStyleClass().add("brand-kicker");
        badge.setStyle("-fx-text-fill: #E60028;");
        List<String> names = itinerary.stationNames();
        Label title = new Label(names.get(0) + " → " + names.get(names.size() - 1));
        title.getStyleClass().add("empty-title");
        title.setWrapText(true);
        String change = itinerary.transferStations() == null || itinerary.transferStations().isEmpty()
                ? "Direct journey — no line change"
                : "Change at: " + String.join(", ", itinerary.transferStations());
        Label meta = new Label(String.join(" → ", itinerary.lines())
                + "\n"
                + change
                + "\nLine changes: " + itinerary.interchanges()
                + "  ·  Travel segments: " + itinerary.hops()
                + "  ·  Stations on path: " + names.size()
                + "\nEstimated time: " + ItineraryPresenter.durationLabel(itinerary.durationSeconds())
                + "  ·  Fare: " + fare);
        meta.setWrapText(true);
        meta.setMinHeight(USE_PREF_SIZE);
        Button details = new Button("View Details");
        details.getStyleClass().add("ghost-button");
        details.setOnAction(event -> {
            event.consume();
            select(itinerary);
            onDetails.run();
        });
        Button map = new Button("View on Map");
        map.getStyleClass().add("ghost-button");
        map.setOnAction(event -> {
            event.consume();
            select(itinerary);
            onMap.run();
        });
        VBox box = new VBox(6, badge, title, meta, new HBox(8, details, map));
        box.setPadding(new Insets(12));
        box.getStyleClass().add("journey-card");
        box.setUserData(itinerary);
        box.setOnMouseClicked(event -> select(itinerary));
        return box;
    }
}
