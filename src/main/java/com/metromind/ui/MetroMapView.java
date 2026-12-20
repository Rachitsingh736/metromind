package com.metromind.ui;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.metromind.network.NetworkGraph;
import com.metromind.network.TravelItinerary;

import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

/**
 * Schematic metro map generated from NetworkGraph. Not a geographic GPS map.
 */
public final class MetroMapView extends BorderPane {

    private final Pane canvas = new Pane();
    private final Group world = new Group();
    private NetworkGraph graph;
    private TravelItinerary highlight;
    private double dragX;
    private double dragY;

    public MetroMapView() {
        canvas.getChildren().add(world);
        canvas.widthProperty().addListener((obs, oldValue, newValue) -> fitToWorld());
        canvas.heightProperty().addListener((obs, oldValue, newValue) -> fitToWorld());
        canvas.setPrefSize(900, 420);
        canvas.setStyle("-fx-background-color: #F3F6FA;");
        ScrollPane scroller = new ScrollPane(canvas);
        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        scroller.setPannable(true);
        setCenter(scroller);
        Button zoomIn = new Button("+");
        Button zoomOut = new Button("−");
        Button fit = new Button("Fit Network");
        Button fitJourney = new Button("Fit Journey");
        zoomIn.setOnAction(event -> {
            world.setScaleX(world.getScaleX() * 1.15);
            world.setScaleY(world.getScaleY() * 1.15);
        });
        zoomOut.setOnAction(event -> {
            world.setScaleX(world.getScaleX() / 1.15);
            world.setScaleY(world.getScaleY() / 1.15);
        });
        fit.setOnAction(event -> fitToWorld());
        fitJourney.setOnAction(event -> {
            render();
            fitToWorld();
        });
        Label title = new Label("Metro Network Map — Schematic");
        title.getStyleClass().add("page-title");
        Label note = new Label("Academic simulation. Not official Delhi Metro geography or live tracking.");
        note.getStyleClass().add("disclaimer");
        HBox tools = new HBox(8, zoomIn, zoomOut, fit, fitJourney);
        tools.setPadding(new Insets(0, 0, 8, 0));
        setTop(new javafx.scene.layout.VBox(6, title, note, tools));
        canvas.addEventFilter(ScrollEvent.SCROLL, event -> {
            double factor = event.getDeltaY() > 0 ? 1.08 : 1 / 1.08;
            world.setScaleX(world.getScaleX() * factor);
            world.setScaleY(world.getScaleY() * factor);
            event.consume();
        });
        canvas.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            dragX = event.getX();
            dragY = event.getY();
        });
        canvas.addEventFilter(MouseEvent.MOUSE_DRAGGED, event -> {
            world.setTranslateX(world.getTranslateX() + event.getX() - dragX);
            world.setTranslateY(world.getTranslateY() + event.getY() - dragY);
            dragX = event.getX();
            dragY = event.getY();
        });
    }

    public void show(NetworkGraph graph, TravelItinerary highlight) {
        this.graph = graph;
        this.highlight = highlight;
        render();
        fitToWorld();
    }

    public void focusJourney() {
        render();
        fitToWorld();
        requestFocus();
    }

    public void show(NetworkGraph graph) {
        show(graph, null);
    }

    private void render() {
        world.getChildren().clear();
        if (graph == null) {
            world.getChildren().add(new Text(20, 40, "No network graph is loaded."));
            return;
        }
        List<String> lines = graph.lineCodes();
        if (lines.isEmpty()) {
            world.getChildren().add(new Text(20, 40, "No metro lines are configured."));
            return;
        }
        Map<Integer, Point2D> positions = new HashMap<>();
        double spacing = 102;
        for (int lane = 0; lane < lines.size(); lane++) {
            String code = lines.get(lane);
            List<Integer> stops = graph.orderedStationIds(code);
            double y = 90 + lane * 150;
            Color color = Color.web(graph.lineColor(code));
            Point2D previous = null;
            for (int i = 0; i < stops.size(); i++) {
                int stationId = stops.get(i);
                double x = 70 + i * spacing;
                Point2D point = positions.get(stationId);
                if (point == null) {
                    point = new Point2D(x, y);
                    positions.put(stationId, point);
                }
                if (previous != null) {
                    Line edge = new Line(previous.getX(), previous.getY(), point.getX(), point.getY());
                    boolean selected = highlighted(stationId, stops.get(i - 1));
                    edge.setStroke(color);
                    edge.setStrokeWidth(selected ? 8 : 4);
                    edge.setOpacity(highlight == null || selected ? 1.0 : 0.28);
                    world.getChildren().add(edge);
                }
                previous = point;
            }
        }
        for (Map.Entry<Integer, Point2D> entry : positions.entrySet()) {
            int stationId = entry.getKey();
            Point2D point = entry.getValue();
            boolean interchange = graph.lines(stationId).size() > 1;
            Circle node = new Circle(point.getX(), point.getY(), interchange ? 9 : 6);
            node.setFill(Color.WHITE);
            node.setStroke(Color.web("#10213D"));
            node.setStrokeWidth(isOnHighlight(stationId) ? 4.2 : 2.2);
            node.setOpacity(highlight == null || isOnHighlight(stationId) ? 1.0 : 0.35);
            Tooltip.install(node, new Tooltip(graph.name(stationId)
                    + "\n"
                    + String.join(" / ", graph.lines(stationId).stream().map(graph::lineName).toList())));
            int index = (int) Math.round((point.getX() - 70) / spacing);
            double offset = interchange || index % 2 == 0 ? -19 : 29;
            Text label = new Text(graph.name(stationId));
            label.setFont(Font.font("System", interchange ? FontWeight.BOLD : FontWeight.NORMAL, 13));
            label.setFill(Color.web("#10213D"));
            label.setX(point.getX() - label.getLayoutBounds().getWidth() / 2);
            label.setY(point.getY() + offset);
            world.getChildren().addAll(node, label);
        }
        double legendY = 90 + lines.size() * 150;
        for (int i = 0; i < lines.size(); i++) {
            String code = lines.get(i);
            Line sample = new Line(70, legendY + i * 18, 110, legendY + i * 18);
            sample.setStroke(Color.web(graph.lineColor(code)));
            sample.setStrokeWidth(4);
            Text caption = new Text(120, legendY + i * 18 + 4, graph.lineName(code) + " (sample corridor)");
            world.getChildren().addAll(sample, caption);
        }
        javafx.application.Platform.runLater(this::fitToWorld);
    }

    private void fitToWorld() {
        javafx.geometry.Bounds bounds = world.getBoundsInLocal();
        double viewW = Math.max(1, canvas.getWidth());
        double viewH = Math.max(1, canvas.getHeight());
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            return;
        }
        double scale = Math.min(viewW / (bounds.getWidth() + 48), viewH / (bounds.getHeight() + 48));
        scale = Math.max(0.35, Math.min(1.4, scale));
        world.setScaleX(scale);
        world.setScaleY(scale);
        // JavaFX scales a Group around its centre, not the origin.
        world.setTranslateX(viewW / 2 - bounds.getCenterX());
        world.setTranslateY(viewH / 2 - bounds.getCenterY());
    }

    private boolean isOnHighlight(int stationId) {
        return highlight != null && highlight.stationIds().contains(stationId);
    }

    private boolean highlighted(int a, int b) {
        if (highlight == null) {
            return false;
        }
        List<Integer> ids = highlight.stationIds();
        for (int i = 1; i < ids.size(); i++) {
            if ((ids.get(i) == a && ids.get(i - 1) == b)
                    || (ids.get(i) == b && ids.get(i - 1) == a)) {
                return true;
            }
        }
        return false;
    }
}
