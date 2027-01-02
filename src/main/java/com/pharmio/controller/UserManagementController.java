package com.pharmio.controller;

import com.pharmio.dao.AccountDAO;
import com.pharmio.dao.StaffDAO;
import com.pharmio.model.UserAccount;
import com.pharmio.model.UserSession;
import com.pharmio.model.entity.Staff;
import com.pharmio.util.SearchableComboBox;
import com.pharmio.util.TablePaginationHelper;
import java.util.Optional;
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

/** Controller for User Account Management. */
public class UserManagementController {

  @FXML private TextField searchField;
  @FXML private ComboBox<String> statusFilter;
  @FXML private ComboBox<String> roleFilter;

  @FXML private Label selectionHintLabel;
  @FXML private Button updateBtn;
  @FXML private Button resetPwdBtn;
  @FXML private Button toggleStatusBtn;

  @FXML private TableView<UserAccount> accountTable;
  @FXML private javafx.scene.control.Pagination pagination;
  @FXML private TableColumn<UserAccount, String> idCol;
  @FXML private TableColumn<UserAccount, String> usernameCol;
  @FXML private TableColumn<UserAccount, String> fullNameCol;
  @FXML private TableColumn<UserAccount, String> roleCol;
  @FXML private TableColumn<UserAccount, String> emailCol;
  @FXML private TableColumn<UserAccount, String> phoneCol;
  @FXML private TableColumn<UserAccount, String> statusCol;

  private final ObservableList<UserAccount> masterData = FXCollections.observableArrayList();
  private FilteredList<UserAccount> filteredData;

  @FXML
  public void initialize() {
    setupFilters();
    setupTable();
    loadData();
    setupSelectionListener();
  }

  private void setupFilters() {
    statusFilter.setItems(FXCollections.observableArrayList("All Status", "Active", "Inactive"));
    statusFilter.setValue("All Status");

    roleFilter.setItems(
        FXCollections.observableArrayList(
            "All Roles", "Admin", "Pharmacist", "WarehouseStaff", "Manager"));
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

    statusCol.setCellFactory(col ->
        new TableCell<>() {
          @Override
          protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
              setText(null);
              setStyle("");
            } else {
              setText(item);
              setStyle(
                  "Active".equals(item)
                      ? "-fx-text-fill: #22A06B; -fx-font-weight: bold;"
                      : "-fx-text-fill: #EF4444; -fx-font-weight: bold;");
            }
          }
        });

    filteredData = new FilteredList<>(masterData, p -> true);
    TablePaginationHelper.bind(
        accountTable, pagination, filteredData, TablePaginationHelper.DEFAULT_PAGE_SIZE);
  }

  private void loadData() {
    try {
      masterData.setAll(new AccountDAO().findAll());
    } catch (Exception e) {
      masterData.clear();
    }
  }

  private void setupSelectionListener() {
    accountTable
        .getSelectionModel()
        .selectedItemProperty()
        .addListener((obs, oldSel, newSel) -> {
          boolean hasSelection = newSel != null;
          updateBtn.setDisable(!hasSelection);
          resetPwdBtn.setDisable(!hasSelection);
          toggleStatusBtn.setDisable(!hasSelection);
          if (hasSelection) {
            selectionHintLabel.setText(
                "Selected: " + newSel.getFullName() + " (" + newSel.getUsername() + ")");
            toggleStatusBtn.setText(
                "Active".equals(newSel.getStatus()) ? "Deactivate" : "Activate");
          } else {
            selectionHintLabel.setText(
                "Select an account to update, reset password, or change status.");
          }
        });
  }

  private void applyFilters() {
    String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
    String status = statusFilter.getValue();
    String role = roleFilter.getValue();

    filteredData.setPredicate(acc -> {
      boolean matchesQuery =
          query.isEmpty()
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

  private boolean canModify(UserAccount target) {
    UserSession session = UserSession.getInstance();
    if (session != null
        && session.getRole() != null
        && session.getRole().equalsIgnoreCase(target.getRole())
        && !session.getUsername().equalsIgnoreCase(target.getUsername())) {
      new Alert(
              Alert.AlertType.ERROR,
              "You cannot modify another user with the same role (" + target.getRole() + ").",
              ButtonType.OK)
          .showAndWait();
      return false;
    }
    return true;
  }

  @FXML
  private void handleUpdateAccount() {
    UserAccount selected = accountTable.getSelectionModel().getSelectedItem();
    if (selected != null && canModify(selected)) {
      showAccountFormDialog(selected);
    }
  }

  private void showAccountFormDialog(UserAccount existing) {
    boolean isEdit = existing != null;
    Dialog<UserAccount> dialog = new Dialog<>();
    dialog.setTitle(isEdit ? "Update User Account" : "Create User Account");
    dialog.setHeaderText(
        isEdit
            ? "Edit account details for " + existing.getUsername()
            : "Enter new employee account details");

    ButtonType saveBtnType =
        new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

    GridPane grid = new GridPane();
    grid.setHgap(12);
    grid.setVgap(12);
    grid.setPadding(new Insets(20));

    TextField usernameField = new TextField(isEdit ? existing.getUsername() : "");
    usernameField.setDisable(isEdit);
    ComboBox<Staff> staffBox = new ComboBox<>();
    staffBox.setCellFactory(lv ->
        new javafx.scene.control.ListCell<>() {
          @Override
          protected void updateItem(Staff item, boolean empty) {
            super.updateItem(item, empty);
            setText(
                empty || item == null
                    ? null
                    : item.getStaffCode()
                        + " - "
                        + item.getFullName()
                        + " ("
                        + item.getJobTitle()
                        + ")");
          }
        });
    staffBox.setButtonCell(staffBox.getCellFactory().call(null));
    if (!isEdit) {
      try {
        ObservableList<Staff> staffList =
            FXCollections.observableArrayList(new StaffDAO().findAllActive());
        SearchableComboBox.makeSearchable(
            staffBox,
            staffList,
            s -> s.getStaffCode() + " - " + s.getFullName() + " (" + s.getJobTitle() + ")");
        if (!staffList.isEmpty()) {
          staffBox.setValue(staffList.get(0));
        }
      } catch (Exception ignored) {
      }
    }
    ComboBox<String> roleBox =
        new ComboBox<>(
            FXCollections.observableArrayList("Admin", "Pharmacist", "WarehouseStaff", "Manager"));
    roleBox.setValue(isEdit ? existing.getRole() : "Pharmacist");
    ComboBox<String> statusBox =
        new ComboBox<>(FXCollections.observableArrayList("Active", "Inactive"));
    statusBox.setValue(isEdit ? existing.getStatus() : "Active");
    PasswordField pwdField = new PasswordField();
    pwdField.setPromptText("Initial password");

    int row = 0;
    if (!isEdit) {
      grid.add(new Label("Employee (Staff):"), 0, row);
      grid.add(staffBox, 1, row++);
    }
    grid.add(new Label("Username:"), 0, row);
    grid.add(usernameField, 1, row++);
    grid.add(new Label("Role:"), 0, row);
    grid.add(roleBox, 1, row++);
    grid.add(new Label("Status:"), 0, row);
    grid.add(statusBox, 1, row++);
    if (!isEdit) {
      grid.add(new Label("Password:"), 0, row);
      grid.add(pwdField, 1, row);
    }

    dialog.getDialogPane().setContent(grid);

    dialog.setResultConverter(btn -> {
      if (btn == saveBtnType) {
        try {
          AccountDAO dao = new AccountDAO();
          boolean active = "Active".equals(statusBox.getValue());
          if (isEdit) {
            dao.update(Integer.parseInt(existing.getAccountId()), roleBox.getValue(), active);
          } else if (staffBox.getValue() != null) {
            dao.insert(
                staffBox.getValue().getStaffId(),
                usernameField.getText().trim(),
                pwdField.getText(),
                roleBox.getValue(),
                active);
          }
          loadData();
        } catch (Exception e) {
          new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage(), ButtonType.OK)
              .showAndWait();
        }
      }
      return null;
    });

    dialog.showAndWait();
  }

  @FXML
  private void handleResetPassword() {
    UserAccount selected = accountTable.getSelectionModel().getSelectedItem();
    if (selected == null || !canModify(selected)) return;

    Dialog<ButtonType> dialog = new Dialog<>();
    dialog.setTitle("Reset Password");
    dialog.setHeaderText(
        "Reset password for " + selected.getFullName() + " (" + selected.getUsername() + ")");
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
      try {
        new AccountDAO().resetPassword(Integer.parseInt(selected.getAccountId()), newPwd.getText());
        Alert info =
            new Alert(
                Alert.AlertType.INFORMATION,
                "Password has been reset successfully.",
                ButtonType.OK);
        info.setHeaderText(null);
        info.showAndWait();
      } catch (Exception e) {
        new Alert(
                Alert.AlertType.ERROR, "Failed to reset password: " + e.getMessage(), ButtonType.OK)
            .showAndWait();
      }
    }
  }

  @FXML
  private void handleToggleStatus() {
    UserAccount selected = accountTable.getSelectionModel().getSelectedItem();
    if (selected == null) return;
    UserSession session = UserSession.getInstance();
    if (session != null
        && session.getUsername().equalsIgnoreCase(selected.getUsername())
        && "Active".equals(selected.getStatus())) {
      new Alert(Alert.AlertType.ERROR, "You cannot deactivate your own account.", ButtonType.OK)
          .showAndWait();
      return;
    }
    if (!canModify(selected)) return;

    String nextStatus = "Active".equals(selected.getStatus()) ? "Inactive" : "Active";
    Alert confirm =
        new Alert(
            Alert.AlertType.CONFIRMATION,
            "Change status of " + selected.getUsername() + " to " + nextStatus + "?",
            ButtonType.YES,
            ButtonType.NO);
    confirm.setHeaderText("Confirm Status Change");
    confirm
        .showAndWait()
        .ifPresent(btn -> {
          if (btn == ButtonType.YES) {
            try {
              new AccountDAO()
                  .updateStatus(
                      Integer.parseInt(selected.getAccountId()), "Active".equals(nextStatus));
              selected.setStatus(nextStatus);
              accountTable.refresh();
              toggleStatusBtn.setText("Active".equals(nextStatus) ? "Deactivate" : "Activate");
            } catch (Exception e) {
              new Alert(
                      Alert.AlertType.ERROR,
                      "Failed to update status: " + e.getMessage(),
                      ButtonType.OK)
                  .showAndWait();
            }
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

    ComboBox<String> roleSelect =
        new ComboBox<>(
            FXCollections.observableArrayList("Admin", "Pharmacist", "Warehouse Staff", "Manager"));
    roleSelect.setValue("Pharmacist");

    CheckBox p1 = new CheckBox("Manage User Accounts");
    CheckBox p2 = new CheckBox("Manage Medicines & Prices");
    CheckBox p3 = new CheckBox("Manage Suppliers & Imports");
    CheckBox p4 = new CheckBox("Process Sales & Prescriptions");
    CheckBox p5 = new CheckBox("View Business Dashboard & Reports");

    Runnable updateChecks =
        () -> {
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
