
package com.metromind.controller;

import com.metromind.MetroMindApp;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.stage.Stage;
import javafx.scene.Scene;

import java.io.IOException;

public class MetroMindNavigation {

    public static void goToLogin(Node source) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    MetroMindApp.class.getResource("/fxml/Login.fxml")
            );

            Parent root = loader.load();

            Stage stage = (Stage) source.getScene().getWindow();

            stage.setScene(new Scene(root, 1000, 650));
            stage.setTitle("MetroMind - Login");
            stage.centerOnScreen();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
