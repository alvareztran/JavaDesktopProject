package com.pharmio.controller;

import com.pharmio.dao.CustomerDAO;
import com.pharmio.model.Customer;
import java.time.LocalDate;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/** Controller for Customer Information Management. */
public class CustomerManagementController {

  @FXML private TextField searchField;

  @FXML private Label selectionHintLabel;
  @FXML private Button detailsBtn;
  @FXML private Button historyBtn;
  @FXML private Button updateBtn;
  @FXML private Button deleteBtn;

  @FXML private TableView<Customer> customerTable;
  @FXML private javafx.scene.control.Pagination pagination;
  @FXML private TableColumn<Customer, String> idCol;
  @FXML private TableColumn<Customer, String> nameCol;
  @FXML private TableColumn<Customer, String> genderCol;
  @FXML private TableColumn<Customer, String> dobCol;
  @FXML private TableColumn<Customer, String> phoneCol;
  @FXML private TableColumn<Customer, String> addressCol;
  @FXML private TableColumn<Customer, String> createdCol;

  private final ObservableList<Customer> masterData = FXCollections.observableArrayList();
  private FilteredList<Customer> filteredData;

  @FXML
  public void initialize() {
    setupTable();
    loadData();
    setupSearch();
    setupSelectionListener();
  }

  private void setupTable() {
    idCol.setCellValueFactory(c -> c.getValue().customerIdProperty());
    nameCol.setCellValueFactory(c -> c.getValue().fullNameProperty());
    genderCol.setCellValueFactory(c -> c.getValue().genderProperty());
    dobCol.setCellValueFactory(c -> c.getValue().dateOfBirthProperty());
    phoneCol.setCellValueFactory(c -> c.getValue().phoneNumberProperty());
    addressCol.setCellValueFactory(c -> c.getValue().addressProperty());
    createdCol.setCellValueFactory(c -> c.getValue().createdDateProperty());

    filteredData = new FilteredList<>(masterData, p -> true);
    com.pharmio.util.TablePaginationHelper.bind(
        customerTable,
        pagination,
        filteredData,
        com.pharmio.util.TablePaginationHelper.DEFAULT_PAGE_SIZE);
  }

  private void loadData() {
    try {
      masterData.setAll(new CustomerDAO().findAll());
    } catch (Exception e) {
      masterData.clear();
    }
  }

  private void setupSearch() {
    searchField
        .textProperty()
        .addListener((obs, o, n) -> {
          String query = n == null ? "" : n.trim().toLowerCase();
          filteredData.setPredicate(cus ->
              query.isEmpty()
                  || cus.getFullName().toLowerCase().contains(query)
                  || cus.getPhoneNumber().toLowerCase().contains(query));
        });
  }

  private void setupSelectionListener() {
    customerTable
        .getSelectionModel()
        .selectedItemProperty()
        .addListener((obs, oldSel, newSel) -> {
          boolean has = newSel != null;
          detailsBtn.setDisable(!has);
          historyBtn.setDisable(!has);
          updateBtn.setDisable(!has);
          deleteBtn.setDisable(!has);
          selectionHintLabel.setText(
              has
                  ? "Selected: " + newSel.getFullName() + " (" + newSel.getPhoneNumber() + ")"
                  : "Select a customer to view details, update, or check purchase history.");
        });
  }

  @FXML
  private void handleCreateCustomer() {
    showCustomerFormDialog(null);
  }

  @FXML
  private void handleUpdateCustomer() {
    Customer selected = customerTable.getSelectionModel().getSelectedItem();
    if (selected != null) {
      showCustomerFormDialog(selected);
    }
  }

  private void showCustomerFormDialog(Customer existing) {
    boolean isEdit = existing != null;
    String[] clinical = new String[] {"", ""};
    if (isEdit) {
      try {
        clinical = new CustomerDAO().findClinicalInfo(Integer.parseInt(existing.getCustomerId()));
      } catch (Exception ignored) {
      }
    }

    Dialog<ButtonType> dialog = new Dialog<>();
    dialog.setTitle(isEdit ? "Update Customer" : "Create Customer");
    dialog.setHeaderText(
        isEdit ? "Edit " + existing.getFullName() : "Enter new customer information");

    ButtonType saveBtn =
        new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
    dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

    GridPane grid = new GridPane();
    grid.setHgap(12);
    grid.setVgap(10);
    grid.setPadding(new Insets(20));

    TextField nameField = new TextField(isEdit ? existing.getFullName() : "");
    ComboBox<String> genderBox =
        new ComboBox<>(FXCollections.observableArrayList("Male", "Female", "Other"));
    String initGender = isEdit && !existing.getGender().isBlank() ? existing.getGender() : "Female";
    genderBox.setValue(initGender);
    LocalDate initDob = LocalDate.of(1995, 1, 1);
    if (isEdit && existing.getDateOfBirth() != null && !existing.getDateOfBirth().isBlank()) {
      try {
        initDob = LocalDate.parse(existing.getDateOfBirth());
      } catch (Exception ignored) {
        initDob = null;
      }
    }
    DatePicker dobPicker = new DatePicker(initDob);
    TextField phoneField = new TextField(isEdit ? existing.getPhoneNumber() : "");
    TextField addressField = new TextField(isEdit ? existing.getAddress() : "");
    TextField allergiesField = new TextField(clinical[0]);
    allergiesField.setPromptText("e.g. Penicillin, Aspirin, None...");
    TextField historyField = new TextField(clinical[1]);
    historyField.setPromptText("e.g. Hypertension, Gastritis, None...");

    grid.add(new Label("Full Name (*):"), 0, 0);
    grid.add(nameField, 1, 0);
    grid.add(new Label("Gender:"), 0, 1);
    grid.add(genderBox, 1, 1);
    grid.add(new Label("Date of Birth:"), 0, 2);
    grid.add(dobPicker, 1, 2);
    grid.add(new Label("Phone Number (*):"), 0, 3);
    grid.add(phoneField, 1, 3);
    grid.add(new Label("Address:"), 0, 4);
    grid.add(addressField, 1, 4);
    grid.add(new Label("Allergies (Rx Safety):"), 0, 5);
    grid.add(allergiesField, 1, 5);
    grid.add(new Label("Medical History:"), 0, 6);
    grid.add(historyField, 1, 6);

    dialog.getDialogPane().setContent(grid);

    Button okButton = (Button) dialog.getDialogPane().lookupButton(saveBtn);
    okButton.addEventFilter(
        ActionEvent.ACTION,
        event -> {
          String fullName = nameField.getText() == null ? "" : nameField.getText().trim();
          String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
          if (fullName.isEmpty() || phone.isEmpty()) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Full Name and Phone Number are required.",
                    ButtonType.OK)
                .showAndWait();
            event.consume();
            return;
          }
          if (!phone.matches("\\d{9,15}")) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Phone Number must contain 9 to 15 digits.",
                    ButtonType.OK)
                .showAndWait();
            event.consume();
            return;
          }
          if (dobPicker.getValue() != null
              && dobPicker.getValue().isAfter(java.time.LocalDate.now())) {
            new Alert(
                    Alert.AlertType.WARNING,
                    "Date of Birth cannot be in the future.",
                    ButtonType.OK)
                .showAndWait();
            event.consume();
            return;
          }
          String dobStr = dobPicker.getValue() != null ? dobPicker.getValue().toString() : null;
          try {
            CustomerDAO dao = new CustomerDAO();
            if (isEdit) {
              dao.update(
                  Integer.parseInt(existing.getCustomerId()),
                  fullName,
                  genderBox.getValue(),
                  dobStr,
                  phone,
                  addressField.getText().trim(),
                  allergiesField.getText().trim(),
                  historyField.getText().trim());
            } else {
              dao.insert(
                  fullName,
                  genderBox.getValue(),
                  dobStr,
                  phone,
                  addressField.getText().trim(),
                  allergiesField.getText().trim(),
                  historyField.getText().trim());
            }
            loadData();
            customerTable.refresh();
          } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, friendlySaveError(ex), ButtonType.OK).showAndWait();
            event.consume();
          }
        });

    dialog.showAndWait();
  }

  private static String friendlySaveError(Exception ex) {
    if (ex instanceof java.sql.SQLException sqlEx) {
      int code = sqlEx.getErrorCode();
      String msg = sqlEx.getMessage() == null ? "" : sqlEx.getMessage().toLowerCase();
      if (code == 2627 || code == 2601 || msg.contains("unique") || msg.contains("duplicate")) {
        return "Phone number already exists. Please enter a different phone number.";
      }
      return "Unable to save customer due to a database error. Please check your input and try"
                 + " again.";
    }
    return "Failed to save customer: " + ex.getMessage();
  }

  @FXML
  private void handleViewDetails() {
    Customer c = customerTable.getSelectionModel().getSelectedItem();
    if (c == null) return;

    String[] clinical = new String[] {"", ""};
    try {
      clinical = new CustomerDAO().findClinicalInfo(Integer.parseInt(c.getCustomerId()));
    } catch (Exception ignored) {
    }

    Alert details = new Alert(Alert.AlertType.INFORMATION);
    details.setTitle("Customer Details");
    details.setHeaderText(c.getFullName() + " (ID: " + c.getCustomerId() + ")");
    details.setContentText(
        "Gender: "
            + c.getGender()
            + "\n"
            + "Date of Birth: "
            + c.getDateOfBirth()
            + "\n"
            + "Phone Number: "
            + c.getPhoneNumber()
            + "\n"
            + "Address: "
            + c.getAddress()
            + "\n"
            + "Allergies: "
            + (clinical[0].isBlank() ? "None" : clinical[0])
            + "\n"
            + "Medical History: "
            + (clinical[1].isBlank() ? "None" : clinical[1])
            + "\n"
            + "Created Date: "
            + c.getCreatedDate());
    details.showAndWait();
  }

  @FXML
  private void handlePurchaseHistory() {
    Customer c = customerTable.getSelectionModel().getSelectedItem();
    if (c == null) return;

    List<String> records = List.of();
    try {
      records = new CustomerDAO().findPurchaseHistory(Integer.parseInt(c.getCustomerId()));
    } catch (Exception e) {
      new Alert(
              Alert.AlertType.ERROR,
              "Failed to load purchase history: " + e.getMessage(),
              ButtonType.OK)
          .showAndWait();
      return;
    }

    String historyText =
        records.isEmpty()
            ? "No purchase history recorded for this customer yet."
            : String.join("\n", records);

    Alert history = new Alert(Alert.AlertType.INFORMATION);
    history.setTitle("Customer Purchase History");
    history.setHeaderText(
        "Purchase History - " + c.getFullName() + " (" + records.size() + " invoice(s))");
    history.setContentText(historyText);
    history.showAndWait();
  }

  @FXML
  private void handleDeleteCustomer() {
    Customer c = customerTable.getSelectionModel().getSelectedItem();
    if (c == null) return;

    try {
      CustomerDAO dao = new CustomerDAO();
      int id = Integer.parseInt(c.getCustomerId());
      if (dao.hasReferences(id)) {
        Alert warn =
            new Alert(
                Alert.AlertType.WARNING,
                "Cannot delete \""
                    + c.getFullName()
                    + "\" because this customer is referenced by existing invoices or"
                    + " prescriptions.",
                ButtonType.OK);
        warn.setHeaderText("Deletion Prevented");
        warn.showAndWait();
        return;
      }
      Alert confirm =
          new Alert(
              Alert.AlertType.CONFIRMATION,
              "Delete customer \"" + c.getFullName() + "\"?",
              ButtonType.YES,
              ButtonType.NO);
      confirm.setHeaderText("Confirm Deletion");
      confirm
          .showAndWait()
          .ifPresent(btn -> {
            if (btn == ButtonType.YES) {
              try {
                dao.delete(id);
                masterData.remove(c);
              } catch (Exception e) {
                new Alert(
                        Alert.AlertType.ERROR,
                        "Failed to delete customer: " + e.getMessage(),
                        ButtonType.OK)
                    .showAndWait();
              }
            }
          });
    } catch (Exception e) {
      new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage(), ButtonType.OK)
          .showAndWait();
    }
  }
}
