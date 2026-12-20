package com.pharmio.controller;

import com.pharmio.model.UserSession;
import com.pharmio.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the Login Screen (UI-first stage with mock authentication).
 */
public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private Button togglePasswordBtn;

    @FXML
    private Label errorLabel;

    private boolean passwordVisible = false;

    @FXML
    public void initialize() {
        // Keep PasswordField and visible TextField synchronized
        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
    }

    @FXML
    private void handleTogglePassword() {
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            visiblePasswordField.setVisible(true);
            visiblePasswordField.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
            togglePasswordBtn.setText("Hide");
        } else {
            passwordField.setVisible(true);
            passwordField.setManaged(true);
            visiblePasswordField.setVisible(false);
            visiblePasswordField.setManaged(false);
            togglePasswordBtn.setText("Show");
        }
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter both username and password.");
            return;
        }

        // Mock role resolution for UI demonstration
        String role = switch (username.toLowerCase()) {
            case "admin" -> "Admin";
            case "pharmacist" -> "Pharmacist";
            case "warehouse" -> "Warehouse Staff";
            case "manager" -> "Manager";
            default -> "Admin";
        };

        String fullName = switch (username.toLowerCase()) {
            case "admin" -> "Nguyen Van Admin";
            case "pharmacist" -> "Tran Thi Pharmacist";
            case "warehouse" -> "Le Van Warehouse";
            case "manager" -> "Pham Thi Manager";
            default -> username;
        };

        UserSession.startSession(username, fullName, role);
        SceneNavigator.navigateTo("/fxml/main_layout.fxml", "Pharmio Pharmacy Management", 1280, 760, false);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
