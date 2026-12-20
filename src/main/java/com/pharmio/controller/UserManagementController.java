package com.pharmio.controller;

import com.pharmio.model.UserAccount;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.Optional;

/**
 * Controller for User Account Management (UI-first stage with mock data).
 */
public class UserManagementController {

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> statusFilter;
    @FXML
    private ComboBox<String> roleFilter;

    @FXML
    private Label selectionHintLabel;
    @FXML
    private Button updateBtn;
    @FXML
    private Button resetPwdBtn;
    @FXML
    private Button toggleStatusBtn;

    @FXML
    private TableView<UserAccount> accountTable;
    @FXML
    private TableColumn<UserAccount, String> idCol;
    @FXML
    private TableColumn<UserAccount, String> usernameCol;
    @FXML
    private TableColumn<UserAccount, String> fullNameCol;
    @FXML
    private TableColumn<UserAccount, String> roleCol;
    @FXML
    private TableColumn<UserAccount, String> emailCol;
    @FXML
    private TableColumn<UserAccount, String> phoneCol;
    @FXML
    private TableColumn<UserAccount, String> statusCol;

    private final ObservableList<UserAccount> masterData = FXCollections.observableArrayList();
    private FilteredList<UserAccount> filteredData;

    @FXML
    public void initialize() {
        setupFilters();
        setupTable();
        loadMockData();
        setupSelectionListener();
    }

    private void setupFilters() {
        statusFilter.setItems(FXCollections.observableArrayList("All Status", "Active", "Inactive"));
        statusFilter.setValue("All Status");

        roleFilter.setItems(
                FXCollections.observableArrayList("All Roles", "Admin", "Pharmacist", "Warehouse Staff", "Manager"));
        roleFilter.setValue("All Roles");

        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        roleFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTable() {
        idCol.setCellValueFactory(c -> c.getValue().accountIdProperty());
        usernameCol.setCellValueFactory(c -> c.getValue().usernameProperty());
        fullNameCol.setCellValueFactory(c -> c.getValue().fullNameProperty());
        roleCol.setCellValueFactory(c -> c.getValue().roleProperty());
        emailCol.setCellValueFactory(c -> c.getValue().emailProperty());
        phoneCol.setCellValueFactory(c -> c.getValue().phoneProperty());
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());

        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("Active".equals(item)
                            ? "-fx-text-fill: #22A06B; -fx-font-weight: bold;"
                            : "-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                }
            }
        });

        filteredData = new FilteredList<>(masterData, p -> true);
        accountTable.setItems(filteredData);
    }

    private void loadMockData() {
        masterData.setAll(
                new UserAccount("ACC-001", "admin", "Nguyen Van Admin", "Admin", "admin@pharmio.vn", "0901234567",
                        "Active"),
                new UserAccount("ACC-002", "pharmacist01", "Tran Thi Lan", "Pharmacist", "lan.tran@pharmio.vn",
                        "0912345678", "Active"),
                new UserAccount("ACC-003", "pharmacist02", "Le Hoang Minh", "Pharmacist", "minh.le@pharmio.vn",
                        "0923456789", "Active"),
                new UserAccount("ACC-004", "warehouse01", "Pham Van Hung", "Warehouse Staff", "hung.pham@pharmio.vn",
                        "0934567890", "Active"),
                new UserAccount("ACC-005", "manager01", "Vo Thi Thu Ha", "Manager", "ha.vo@pharmio.vn", "0945678901",
                        "Active"),
                new UserAccount("ACC-006", "pharmacist03", "Doan Quoc Bao", "Pharmacist", "bao.doan@pharmio.vn",
                        "0956789012", "Inactive"));
    }

    private void setupSelectionListener() {
        accountTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean hasSelection = newSel != null;
            updateBtn.setDisable(!hasSelection);
            resetPwdBtn.setDisable(!hasSelection);
            toggleStatusBtn.setDisable(!hasSelection);
            if (hasSelection) {
                selectionHintLabel.setText("Selected: " + newSel.getFullName() + " (" + newSel.getUsername() + ")");
                toggleStatusBtn.setText("Active".equals(newSel.getStatus()) ? "Deactivate" : "Activate");
            } else {
                selectionHintLabel.setText("Select an account to update, reset password, or change status.");
            }
        });
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();
        String role = roleFilter.getValue();

        filteredData.setPredicate(acc -> {
            boolean matchesQuery = query.isEmpty()
                    || acc.getUsername().toLowerCase().contains(query)
                    || acc.getFullName().toLowerCase().contains(query);
            boolean matchesStatus = "All Status".equals(status) || acc.getStatus().equals(status);
            boolean matchesRole = "All Roles".equals(role) || acc.getRole().equals(role);
            return matchesQuery && matchesStatus && matchesRole;
        });
    }

    @FXML
    private void handleCreateAccount() {
        showAccountFormDialog(null);
    }

    @FXML
    private void handleUpdateAccount() {
        UserAccount selected = accountTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showAccountFormDialog(selected);
        }
    }

    private void showAccountFormDialog(UserAccount existing) {
        boolean isEdit = existing != null;
        Dialog<UserAccount> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update User Account" : "Create User Account");
        dialog.setHeaderText(
                isEdit ? "Edit account details for " + existing.getUsername() : "Enter new employee account details");

        ButtonType saveBtnType = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField usernameField = new TextField(isEdit ? existing.getUsername() : "");
        usernameField.setDisable(isEdit);
        TextField fullNameField = new TextField(isEdit ? existing.getFullName() : "");
        ComboBox<String> roleBox = new ComboBox<>(
                FXCollections.observableArrayList("Admin", "Pharmacist", "Warehouse Staff", "Manager"));
        roleBox.setValue(isEdit ? existing.getRole() : "Pharmacist");
        TextField emailField = new TextField(isEdit ? existing.getEmail() : "");
        TextField phoneField = new TextField(isEdit ? existing.getPhone() : "");
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("Active", "Inactive"));
        statusBox.setValue(isEdit ? existing.getStatus() : "Active");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(fullNameField, 1, 1);
        grid.add(new Label("Role:"), 0, 2);
        grid.add(roleBox, 1, 2);
        grid.add(new Label("Email:"), 0, 3);
        grid.add(emailField, 1, 3);
        grid.add(new Label("Phone:"), 0, 4);
        grid.add(phoneField, 1, 4);
        grid.add(new Label("Status:"), 0, 5);
        grid.add(statusBox, 1, 5);

        if (!isEdit) {
            PasswordField pwdField = new PasswordField();
            pwdField.setPromptText("Initial password");
            grid.add(new Label("Password:"), 0, 6);
            grid.add(pwdField, 1, 6);
        }

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtnType) {
                if (isEdit) {
                    existing.setFullName(fullNameField.getText().trim());
                    existing.setRole(roleBox.getValue());
                    existing.setEmail(emailField.getText().trim());
                    existing.setPhone(phoneField.getText().trim());
                    existing.setStatus(statusBox.getValue());
                    return existing;
                } else {
                    String nextId = String.format("ACC-%03d", masterData.size() + 1);
                    return new UserAccount(
                            nextId,
                            usernameField.getText().trim(),
                            fullNameField.getText().trim(),
                            roleBox.getValue(),
                            emailField.getText().trim(),
                            phoneField.getText().trim(),
                            statusBox.getValue());
                }
            }
            return null;
        });

        Optional<UserAccount> result = dialog.showAndWait();
        result.ifPresent(acc -> {
            if (!isEdit) {
                masterData.add(acc);
            }
            accountTable.refresh();
        });
    }

    @FXML
    private void handleResetPassword() {
        UserAccount selected = accountTable.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("Reset password for " + selected.getFullName() + " (" + selected.getUsername() + ")");
        ButtonType resetType = new ButtonType("Reset Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        PasswordField newPwd = new PasswordField();
        newPwd.setPromptText("New password");
        PasswordField confirmPwd = new PasswordField();
        confirmPwd.setPromptText("Confirm new password");

        grid.add(new Label("New Password:"), 0, 0);
        grid.add(newPwd, 1, 0);
        grid.add(new Label("Confirm Password:"), 0, 1);
        grid.add(confirmPwd, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == resetType) {
            Alert info = new Alert(Alert.AlertType.INFORMATION, "Password has been reset (Mock UI).", ButtonType.OK);
            info.setHeaderText(null);
            info.showAndWait();
        }
    }

    @FXML
    private void handleToggleStatus() {
        UserAccount selected = accountTable.getSelectionModel().getSelectedItem();
        if (selected == null)
            return;

        String nextStatus = "Active".equals(selected.getStatus()) ? "Inactive" : "Active";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Change status of " + selected.getUsername() + " to " + nextStatus + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Confirm Status Change");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                selected.setStatus(nextStatus);
                accountTable.refresh();
                toggleStatusBtn.setText("Active".equals(nextStatus) ? "Deactivate" : "Activate");
            }
        });
    }

    @FXML
    private void handleManageRoles() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Role and Permission Management");
        dialog.setHeaderText("Configure permissions per role (UI Preview)");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox box = new VBox(12);
        box.setPadding(new Insets(16));

        ComboBox<String> roleSelect = new ComboBox<>(
                FXCollections.observableArrayList("Admin", "Pharmacist", "Warehouse Staff", "Manager"));
        roleSelect.setValue("Pharmacist");

        CheckBox p1 = new CheckBox("Manage User Accounts");
        CheckBox p2 = new CheckBox("Manage Medicines & Prices");
        CheckBox p3 = new CheckBox("Manage Suppliers & Imports");
        CheckBox p4 = new CheckBox("Process Sales & Prescriptions");
        CheckBox p5 = new CheckBox("View Business Dashboard & Reports");

        Runnable updateChecks = () -> {
            String r = roleSelect.getValue();
            p1.setSelected("Admin".equals(r));
            p2.setSelected("Pharmacist".equals(r) || "Admin".equals(r));
            p3.setSelected("Warehouse Staff".equals(r));
            p4.setSelected("Pharmacist".equals(r));
            p5.setSelected("Manager".equals(r) || "Admin".equals(r));
        };
        roleSelect.valueProperty().addListener((obs, o, n) -> updateChecks.run());
        updateChecks.run();

        box.getChildren().addAll(new Label("Select Role:"), roleSelect, p1, p2, p3, p4, p5);
        dialog.getDialogPane().setContent(box);
        dialog.showAndWait();
    }
}
