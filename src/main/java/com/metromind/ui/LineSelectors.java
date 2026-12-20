package com.metromind.ui;

import com.metromind.dao.MetroNetworkDAO;

import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;

public final class LineSelectors {

    private LineSelectors() {
    }

    public static void decorate(ComboBox<MetroNetworkDAO.LineRow> lines) {
        lines.setConverter(new StringConverter<>() {
            @Override
            public String toString(MetroNetworkDAO.LineRow row) {
                return row == null ? "" : row.lineName();
            }

            @Override
            public MetroNetworkDAO.LineRow fromString(String string) {
                return null;
            }
        });
        lines.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(MetroNetworkDAO.LineRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.lineName());
            }
        });
        lines.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(MetroNetworkDAO.LineRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.lineName());
            }
        });
    }
}
