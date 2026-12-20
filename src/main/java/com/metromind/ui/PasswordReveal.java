package com.metromind.ui;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.SVGPath;

/**
 * Shows or hides a password without logging or persisting it.
 */
public final class PasswordReveal {

    private PasswordReveal() {
    }

    public static void bind(
            PasswordField hidden,
            TextField visible,
            ToggleButton toggle) {
        visible.managedProperty().bind(visible.visibleProperty());
        hidden.managedProperty().bind(hidden.visibleProperty());
        visible.setVisible(false);
        hidden.setVisible(true);
        toggle.setSelected(false);
        toggle.setText(null);
        toggle.setGraphic(eye(true));
        toggle.setTooltip(new Tooltip("Show password"));
        toggle.setAccessibleText("Show password");
        if (toggle.getParent() instanceof StackPane) {
            StackPane.setAlignment(toggle, Pos.CENTER_RIGHT);
        }
        visible.textProperty().bindBidirectional(hidden.textProperty());
        toggle.selectedProperty().addListener((obs, was, show) -> {
            toggle.setText(null);
            toggle.setGraphic(eye(!show));
            toggle.setTooltip(new Tooltip(show ? "Hide password" : "Show password"));
            toggle.setAccessibleText(show ? "Hide password" : "Show password");
            visible.setVisible(show);
            hidden.setVisible(!show);
            if (show) {
                visible.requestFocus();
                visible.positionCaret(visible.getText() == null ? 0 : visible.getText().length());
            } else {
                hidden.requestFocus();
                hidden.positionCaret(hidden.getText() == null ? 0 : hidden.getText().length());
            }
        });
    }

    public static String value(PasswordField hidden) {
        return hidden.getText() == null ? "" : hidden.getText();
    }

    public static void clear(PasswordField hidden, TextField visible, ToggleButton toggle) {
        hidden.clear();
        if (toggle != null) {
            toggle.setSelected(false);
        }
        if (visible != null) {
            visible.setVisible(false);
        }
        hidden.setVisible(true);
    }

    static Group eye(boolean open) {
        SVGPath outline = new SVGPath();
        outline.setContent("M2 10 C5.5 4.5, 8.5 3, 12 3 C15.5 3, 18.5 4.5, 22 10 C18.5 15.5, 15.5 17, 12 17 C8.5 17, 5.5 15.5, 2 10 Z");
        outline.setFill(Color.TRANSPARENT);
        outline.setStroke(Color.web("#14213d"));
        outline.setStrokeWidth(1.5);
        Circle pupil = new Circle(12, 10, 2.4, Color.web("#14213d"));
        Group icon = new Group(outline, pupil);
        if (!open) {
            Line slash = new Line(4, 16.5, 20, 3.5);
            slash.setStroke(Color.web("#14213d"));
            slash.setStrokeWidth(1.6);
            icon.getChildren().add(slash);
        }
        icon.setMouseTransparent(true);
        return icon;
    }
}
