package com.metromind.util;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public final class EmptyStates {

    private EmptyStates() {
    }

    public static VBox panel(String heading, String explanation, Button action) {
        Label title = new Label(heading);
        title.getStyleClass().add("empty-title");
        Label body = new Label(explanation);
        body.setWrapText(true);
        body.getStyleClass().add("empty-body");
        VBox box = new VBox(10, title, body);
        if (action != null) {
            box.getChildren().add(action);
        }
        box.getStyleClass().add("empty-state");
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMaxWidth(640);
        return box;
    }
}
