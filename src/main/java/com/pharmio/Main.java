package com.pharmio;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.util.DevHotReloader;
import com.pharmio.util.SceneNavigator;
import java.sql.Connection;
import java.sql.SQLException;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

  @Override
  public void start(Stage stage) {
    try (Connection ignored = DatabaseConnection.getConnection()) {
      // Connection test logged by DatabaseConnection
    } catch (SQLException ignored) {
      // Database availability is checked before opening the application.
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
