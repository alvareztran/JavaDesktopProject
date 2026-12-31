package com.pharmio.controller;

import com.pharmio.dao.AccountDAO;
import com.pharmio.model.UserAccount;
import com.pharmio.model.UserSession;
import com.pharmio.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the Login Screen. Authentication is performed against the database.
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

        try {
            AccountDAO accountDAO = new AccountDAO();
            var authResult = accountDAO.authenticate(username, password);
            if (authResult.isPresent()) {
                UserAccount acc = authResult.get();
                int staffId = accountDAO.findStaffIdByUsername(acc.getUsername()).orElse(0);
                UserSession.startSession(staffId, acc.getUsername(), acc.getFullName(), acc.getRole());
                if ("Pharmacist".equalsIgnoreCase(acc.getRole())) {
                    SceneNavigator.navigateTo("/fxml/pharmacist_layout.fxml", "Pharmio - Pharmacy POS (Pharmacist)", 1360, 800, true);
                } else {
                    SceneNavigator.navigateTo("/fxml/main_layout.fxml", "Pharmio Pharmacy Management", 1280, 760, true);
                }
            } else {
                showError("Invalid username or password, or account is inactive.");
            }
        } catch (Exception e) {
            showError("Database connection error: " + e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
