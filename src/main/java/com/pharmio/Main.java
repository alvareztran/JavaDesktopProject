package com.pharmio;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.util.DevHotReloader;
import com.pharmio.util.SceneNavigator;
import javafx.application.Application;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.SQLException;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        try (Connection ignored = DatabaseConnection.getConnection()) {
            // Connection test logged by DatabaseConnection
        } catch (SQLException ignored) {
            // UI continues with mock data even if DB is not available yet
        }

        DevHotReloader.startIfDev();
        SceneNavigator.setPrimaryStage(stage);
        SceneNavigator.navigateTo("/fxml/login.fxml", "Pharmio - Sign In", 900, 620, true);
    }

    @Override
    public void stop() {
        DevHotReloader.stop();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
