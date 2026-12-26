package com.pharmio.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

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
            URL fxmlUrl = resolveResource(fxmlPath);
            if (fxmlUrl == null) {
                throw new IOException("FXML resource not found: " + fxmlPath);
            }
            Parent root = FXMLLoader.load(fxmlUrl);
            Scene scene = primaryStage.getScene();
            if (scene == null) {
                scene = new Scene(root, width, height);
                URL cssUrl = resolveResource("/css/theme.css");
                if (cssUrl != null) {
                    scene.getStylesheets().add(cssUrl.toExternalForm());
                }
                if (DevHotReloader.isDevMode()) {
                    scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                        if (e.getCode() == KeyCode.F5) {
                            DevHotReloader.reloadAll();
                            e.consume();
                        }
                    });
                }
                primaryStage.setScene(scene);
                primaryStage.setMaximized(maximized);
                if (!maximized) {
                    primaryStage.centerOnScreen();
                }
                primaryStage.show();
            } else {
                scene.setRoot(root);
                if (maximized && !primaryStage.isMaximized()) {
                    primaryStage.setMaximized(true);
                } else if (!maximized) {
                    primaryStage.setMaximized(false);
                    primaryStage.setWidth(width);
                    primaryStage.setHeight(height);
                    primaryStage.centerOnScreen();
                }
            }
            primaryStage.setTitle(title);
            if (DevHotReloader.isDevMode()) {
                DevHotReloader.registerScene(scene, () -> navigateTo(fxmlPath, title, width, height, maximized));
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load scene: " + fxmlPath, e);
        }
    }

    /** Switches scenes without changing the current window size or maximized state. */
    public static void navigatePreservingWindow(String fxmlPath, String title) {
        if (primaryStage == null) {
            throw new IllegalStateException("Primary stage has not been initialized.");
        }
        navigateTo(fxmlPath, title, primaryStage.getWidth(), primaryStage.getHeight(), primaryStage.isMaximized());
    }

    public static URL resolveResource(String resourcePath) throws IOException {
        if (DevHotReloader.isDevMode()) {
            String rel = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
            Path devFile = Paths.get("src/main/resources", rel).toAbsolutePath();
            if (Files.exists(devFile)) {
                return devFile.toUri().toURL();
            }
        }
        return SceneNavigator.class.getResource(resourcePath);
    }
}
