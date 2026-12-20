package com.pharmio.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Utility for switching top-level scenes with the application theme applied.
 */
public final class SceneNavigator {

    private static Stage primaryStage;

    private SceneNavigator() {
    }

    public static void setPrimaryStage(Stage stage) {
        primaryStage = stage;
        URL iconUrl = SceneNavigator.class.getResource("/images/pharmio-logo.png");
        if (iconUrl != null) {
            primaryStage.getIcons().add(new Image(iconUrl.toExternalForm()));
        }
    }

    public static void navigateTo(String fxmlPath, String title, double width, double height, boolean maximized) {
        if (primaryStage == null) {
            throw new IllegalStateException("Primary stage has not been initialized.");
        }
        try {
            URL fxmlUrl = SceneNavigator.class.getResource(fxmlPath);
            if (fxmlUrl == null) {
                throw new IOException("FXML resource not found: " + fxmlPath);
            }
            Parent root = FXMLLoader.load(fxmlUrl);
            Scene scene = new Scene(root, width, height);
            URL cssUrl = SceneNavigator.class.getResource("/css/theme.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }
            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
            primaryStage.setMaximized(maximized);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load scene: " + fxmlPath, e);
        }
    }
}
