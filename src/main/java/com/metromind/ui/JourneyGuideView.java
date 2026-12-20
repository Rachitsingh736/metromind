package com.metromind.ui;

import java.math.BigDecimal;

import com.metromind.network.ItineraryPresenter;
import com.metromind.network.NetworkGraph;
import com.metromind.network.TravelItinerary;
import com.metromind.service.FareService;
import com.metromind.util.AdminDisplay;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;

/**
 * Station-by-station timeline and boarding instructions for one itinerary.
 */
public final class JourneyGuideView extends VBox {

    public JourneyGuideView() {
        setSpacing(10);
        setPadding(new Insets(4, 0, 8, 0));
        getStyleClass().add("journey-guide");
        showPlaceholder("Choose a departure and destination, then search routes.");
    }

    public void showPlaceholder(String message) {
        getChildren().setAll(wrap(message));
    }

    public void show(TravelItinerary itinerary, NetworkGraph graph) {
        if (itinerary == null) {
            showPlaceholder("Select a journey card to see every stop and interchange.");
            return;
        }
        ItineraryPresenter.Guide guide = ItineraryPresenter.guide(itinerary, graph);
        VBox timeline = new VBox(0);
        for (int i = 0; i < guide.stops().size(); i++) {
            timeline.getChildren().add(stopRow(guide.stops().get(i), i < guide.stops().size() - 1));
        }
        VBox narrative = new VBox(8);
        Label heading = new Label("YOUR JOURNEY");
        heading.getStyleClass().add("empty-title");
        for (String line : guide.narrative()) {
            Label step = new Label(line);
            step.setWrapText(true);
            step.setMaxWidth(Double.MAX_VALUE);
            narrative.getChildren().add(step);
        }
        Label summary = new Label(summaryText(itinerary, guide));
        summary.setWrapText(true);
        summary.getStyleClass().add("empty-body");
        getChildren().setAll(heading, timeline, new Separator(), narrative, summary);
    }

    private static String summaryText(TravelItinerary itinerary, ItineraryPresenter.Guide guide) {
        String fare;
        try {
            fare = AdminDisplay.rupees(new FareService().calculateFare(itinerary.academicKm()));
        } catch (IllegalArgumentException error) {
            fare = "—";
        }
        int stations = itinerary.stationNames().size();
        int intermediate = Math.max(0, stations - 2);
        return "JOURNEY SUMMARY\n"
                + "Stations on this path: " + stations
                + "  ·  Intermediate stations: " + intermediate
                + "  ·  Travel segments: " + itinerary.hops()
                + "\nLine changes: " + itinerary.interchanges()
                + "  ·  Academic distance: " + BigDecimal.valueOf(itinerary.academicKm()).stripTrailingZeros().toPlainString()
                + " km (1.5 km per hop, not measured DMRC distance)"
                + "\nEstimated duration: " + ItineraryPresenter.durationLabel(itinerary.durationSeconds())
                + "  ·  Estimated fare: " + fare
                + " (academic). Not a live DMRC arrival time.";
    }

    private static HBox stopRow(ItineraryPresenter.StopMark stop, boolean hasNext) {
        Color color = Color.web(stop.lineColor() == null ? "#10213D" : stop.lineColor());
        Circle node = new Circle(stop.role() == ItineraryPresenter.StopRole.VIA ? 5 : 7);
        node.setFill(stop.role() == ItineraryPresenter.StopRole.INTERCHANGE ? Color.WHITE : color);
        node.setStroke(color);
        node.setStrokeWidth(2.2);
        VBox rail = new VBox();
        rail.setAlignment(Pos.TOP_CENTER);
        rail.setMinWidth(18);
        rail.getChildren().add(node);
        if (hasNext) {
            Line stem = new Line(0, 0, 0, 22);
            stem.setStroke(color);
            stem.setStrokeWidth(3);
            rail.getChildren().add(stem);
        }
        String marker = switch (stop.role()) {
            case START -> "START";
            case INTERCHANGE -> "CHANGE LINE";
            case DESTINATION -> "DESTINATION";
            case VIA -> stop.lineName();
        };
        Label name = new Label(stop.sequence() + ". " + stop.stationName());
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        Label badge = new Label(marker);
        badge.getStyleClass().add("empty-body");
        if (stop.role() == ItineraryPresenter.StopRole.INTERCHANGE) {
            badge.setText("CHANGE  " + stop.arrivingLineName() + " → " + stop.departingLineName());
        }
        HBox row = new HBox(10, rail, name, badge);
        row.setAlignment(Pos.TOP_LEFT);
        row.setPadding(new Insets(2, 0, 2, 0));
        return row;
    }

    private static Label wrap(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add("empty-body");
        return label;
    }
}
