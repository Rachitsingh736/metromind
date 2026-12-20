package com.metromind.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.metromind.dao.JourneyDAO.Station;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;

/**
 * Editable station picker. The selected value is the station object, never the row index.
 */
public final class StationSearch {

    private StationSearch() {
    }

    public static ComboBox<Station> searchable(
            List<Station> stations,
            Map<Integer, List<String>> linesByStation,
            String prompt) {

        ObservableList<Station> items = FXCollections.observableArrayList(stations);
        FilteredList<Station> filtered = new FilteredList<>(items, station -> true);
        ComboBox<Station> combo = new ComboBox<>(filtered);
        combo.setEditable(true);
        combo.setPromptText(prompt);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setVisibleRowCount(8);
        StringConverter<Station> converter = new StringConverter<>() {
            @Override
            public String toString(Station station) {
                return station == null ? "" : label(station, linesByStation);
            }

            @Override
            public Station fromString(String text) {
                return findExact(items, text, linesByStation);
            }
        };
        combo.setConverter(converter);
        combo.setCellFactory(list -> cell(linesByStation));
        combo.setButtonCell(cell(linesByStation));

        boolean[] adjusting = {false};

        combo.getEditor().textProperty().addListener((obs, previous, query) -> {
            if (adjusting[0]) {
                return;
            }
            Station current = combo.getValue();
            if (current != null && label(current, linesByStation).equals(query)) {
                return;
            }
            adjusting[0] = true;
            try {
                if (current != null) {
                    combo.setValue(null);
                }
            } finally {
                adjusting[0] = false;
            }
            String needle = normalize(query);
            filtered.setPredicate(station -> matches(station, needle, linesByStation));
            if (combo.getEditor().isFocused() && !combo.isShowing()) {
                combo.show();
            }
        });

        combo.valueProperty().addListener((obs, previous, value) -> {
            if (adjusting[0] || value == null) {
                return;
            }
            commit(combo, filtered, value, linesByStation, adjusting);
        });

        combo.focusedProperty().addListener((obs, wasFocused, focused) -> {
            if (focused || combo.isShowing()) {
                return;
            }
            Station match = findExact(items, combo.getEditor().getText(), linesByStation);
            commit(combo, filtered, match, linesByStation, adjusting);
        });

        combo.setOnHidden(event -> {
            Station chosen = combo.getValue();
            if (chosen == null) {
                chosen = findExact(items, combo.getEditor().getText(), linesByStation);
            }
            if (chosen != null) {
                commit(combo, filtered, chosen, linesByStation, adjusting);
            }
        });

        return combo;
    }

    private static void commit(
            ComboBox<Station> combo,
            FilteredList<Station> filtered,
            Station value,
            Map<Integer, List<String>> linesByStation,
            boolean[] adjusting) {

        adjusting[0] = true;
        try {
            filtered.setPredicate(station -> true);
            if (combo.getValue() != value) {
                combo.setValue(value);
            }
            if (value == null) {
                if (!combo.getEditor().isFocused()) {
                    combo.getEditor().clear();
                }
            } else {
                String shown = label(value, linesByStation);
                if (!shown.equals(combo.getEditor().getText())) {
                    combo.getEditor().setText(shown);
                }
            }
        } finally {
            adjusting[0] = false;
        }
    }

    /**
     * Resolves a typed or committed label to one station. An unknown or ambiguous
     * string returns null so a previous station id cannot linger.
     */
    public static Station findExact(
            List<Station> stations,
            String text,
            Map<Integer, List<String>> linesByStation) {

        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        Station nameHit = null;
        for (Station station : stations) {
            if (label(station, linesByStation).equalsIgnoreCase(trimmed)) {
                return station;
            }
            if (station.getStationName() != null
                    && station.getStationName().equalsIgnoreCase(trimmed)) {
                if (nameHit != null && nameHit.getStationId() != station.getStationId()) {
                    return null;
                }
                nameHit = station;
            }
        }
        return nameHit;
    }

    public static boolean matches(
            Station station,
            String needle,
            Map<Integer, List<String>> linesByStation) {
        needle = normalize(needle);
        if (needle.isBlank()) {
            return true;
        }
        String hay = normalize(station.getStationName()
                + " "
                + (station.getStationCode() == null ? "" : station.getStationCode())
                + " "
                + String.join(" ", lineNames(station, linesByStation)));
        if (hay.contains(needle)) {
            return true;
        }
        for (String word : hay.split(" ")) {
            if (word.startsWith(needle)) {
                return true;
            }
        }
        return false;
    }

    public static String label(Station station, Map<Integer, List<String>> linesByStation) {
        List<String> lines = lineNames(station, linesByStation);
        if (lines.isEmpty()) {
            return station.getStationName();
        }
        return station.getStationName() + " · " + String.join(" / ", lines);
    }

    private static List<String> lineNames(
            Station station,
            Map<Integer, List<String>> linesByStation) {
        List<String> lines = new ArrayList<>(
                linesByStation.getOrDefault(station.getStationId(), List.of()));
        lines.sort(String.CASE_INSENSITIVE_ORDER);
        return lines;
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private static ListCell<Station> cell(Map<Integer, List<String>> linesByStation) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Station station, boolean empty) {
                super.updateItem(station, empty);
                setText(empty || station == null ? null : label(station, linesByStation));
            }
        };
    }
}
