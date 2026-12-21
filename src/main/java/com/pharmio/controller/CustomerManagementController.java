package com.pharmio.controller;

import com.pharmio.dao.CustomerDAO;
import com.pharmio.model.Customer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Controller for Customer Information Management (UI-first stage with mock
 * data).
 */
public class CustomerManagementController {

    @FXML
    private TextField searchField;

    @FXML
    private Label selectionHintLabel;
    @FXML
    private Button detailsBtn;
    @FXML
    private Button historyBtn;
    @FXML
    private Button updateBtn;
    @FXML
    private Button deleteBtn;

    @FXML
    private TableView<Customer> customerTable;
    @FXML
    private javafx.scene.control.Pagination pagination;
    @FXML
    private TableColumn<Customer, String> idCol;
    @FXML
    private TableColumn<Customer, String> nameCol;
    @FXML
    private TableColumn<Customer, String> genderCol;
    @FXML
    private TableColumn<Customer, String> dobCol;
    @FXML
    private TableColumn<Customer, String> phoneCol;
    @FXML
    private TableColumn<Customer, String> emailCol;
    @FXML
    private TableColumn<Customer, String> addressCol;
    @FXML
    private TableColumn<Customer, String> createdCol;

    private final ObservableList<Customer> masterData = FXCollections.observableArrayList();
    private FilteredList<Customer> filteredData;

    @FXML
    public void initialize() {
        setupTable();
        loadMockData();
        setupSearch();
        setupSelectionListener();
    }

    private void setupTable() {
        idCol.setCellValueFactory(c -> c.getValue().customerIdProperty());
        nameCol.setCellValueFactory(c -> c.getValue().fullNameProperty());
        genderCol.setCellValueFactory(c -> c.getValue().genderProperty());
        dobCol.setCellValueFactory(c -> c.getValue().dateOfBirthProperty());
        phoneCol.setCellValueFactory(c -> c.getValue().phoneNumberProperty());
        emailCol.setCellValueFactory(c -> c.getValue().emailProperty());
        addressCol.setCellValueFactory(c -> c.getValue().addressProperty());
        createdCol.setCellValueFactory(c -> c.getValue().createdDateProperty());

        filteredData = new FilteredList<>(masterData, p -> true);
        com.pharmio.util.TablePaginationHelper.bind(customerTable, pagination, filteredData,
                com.pharmio.util.TablePaginationHelper.DEFAULT_PAGE_SIZE);
    }

    private void loadMockData() {
        try {
            masterData.setAll(new CustomerDAO().findAll());
        } catch (Exception e) {
            masterData.clear();
        }
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, o, n) -> {
            String query = n == null ? "" : n.trim().toLowerCase();
            filteredData.setPredicate(cus -> query.isEmpty()
                    || cus.getFullName().toLowerCase().contains(query)
                    || cus.getPhoneNumber().toLowerCase().contains(query));
        });
    }

    private void setupSelectionListener() {
        customerTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            historyBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            deleteBtn.setDisable(!has);
            selectionHintLabel.setText(has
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
        Dialog<Customer> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Customer" : "Create Customer");
        dialog.setHeaderText(isEdit ? "Edit " + existing.getFullName() : "Enter new customer information");

        ButtonType saveBtn = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(isEdit ? existing.getFullName() : "");
        ComboBox<String> genderBox = new ComboBox<>(FXCollections.observableArrayList("Male", "Female", "Other"));
        genderBox.setValue(isEdit ? existing.getGender() : "Female");
        DatePicker dobPicker = new DatePicker(
                isEdit ? LocalDate.parse(existing.getDateOfBirth()) : LocalDate.of(1995, 1, 1));
        TextField phoneField = new TextField(isEdit ? existing.getPhoneNumber() : "");
        TextField emailField = new TextField(isEdit ? existing.getEmail() : "");
        TextField addressField = new TextField(isEdit ? existing.getAddress() : "");

        grid.add(new Label("Full Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Gender:"), 0, 1);
        grid.add(genderBox, 1, 1);
        grid.add(new Label("Date of Birth:"), 0, 2);
        grid.add(dobPicker, 1, 2);
        grid.add(new Label("Phone Number:"), 0, 3);
        grid.add(phoneField, 1, 3);
        grid.add(new Label("Email:"), 0, 4);
        grid.add(emailField, 1, 4);
        grid.add(new Label("Address:"), 0, 5);
        grid.add(addressField, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                String dobStr = dobPicker.getValue() != null ? dobPicker.getValue().toString() : "";
                if (isEdit) {
                    existing.setFullName(nameField.getText().trim());
                    existing.setGender(genderBox.getValue());
                    existing.setDateOfBirth(dobStr);
                    existing.setPhoneNumber(phoneField.getText().trim());
                    existing.setEmail(emailField.getText().trim());
                    existing.setAddress(addressField.getText().trim());
                    return existing;
                } else {
                    String nextId = String.format("CUS-%03d", masterData.size() + 1);
                    return new Customer(nextId, nameField.getText().trim(), genderBox.getValue(), dobStr,
                            phoneField.getText().trim(), emailField.getText().trim(), addressField.getText().trim(),
                            LocalDate.now().toString(), List.of());
                }
            }
            return null;
        });

        Optional<Customer> res = dialog.showAndWait();
        res.ifPresent(cus -> {
            if (!isEdit)
                masterData.add(cus);
            customerTable.refresh();
        });
    }

    @FXML
    private void handleViewDetails() {
        Customer c = customerTable.getSelectionModel().getSelectedItem();
        if (c == null)
            return;

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Customer Details");
        details.setHeaderText(c.getFullName() + " (" + c.getCustomerId() + ")");
        details.setContentText(
                "Gender: " + c.getGender() + "\n"
                        + "Date of Birth: " + c.getDateOfBirth() + "\n"
                        + "Phone Number: " + c.getPhoneNumber() + "\n"
                        + "Email: " + c.getEmail() + "\n"
                        + "Address: " + c.getAddress() + "\n"
                        + "Created Date: " + c.getCreatedDate());
        details.showAndWait();
    }

    @FXML
    private void handlePurchaseHistory() {
        Customer c = customerTable.getSelectionModel().getSelectedItem();
        if (c == null)
            return;

        String historyText = c.getPurchaseHistory().isEmpty()
                ? "No purchase history recorded for this customer yet."
                : String.join("\n", c.getPurchaseHistory());

        Alert history = new Alert(Alert.AlertType.INFORMATION);
        history.setTitle("Customer Purchase History");
        history.setHeaderText("Purchase History - " + c.getFullName());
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
                Alert warn = new Alert(Alert.AlertType.WARNING,
                        "Cannot delete \"" + c.getFullName() + "\" because this customer is referenced by existing invoices or prescriptions.",
                        ButtonType.OK);
                warn.setHeaderText("Deletion Prevented");
                warn.showAndWait();
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete customer \"" + c.getFullName() + "\"?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("Confirm Deletion");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    try {
                        dao.delete(id);
                        masterData.remove(c);
                    } catch (Exception e) {
                        new Alert(Alert.AlertType.ERROR, "Failed to delete customer: " + e.getMessage(), ButtonType.OK).showAndWait();
                    }
                }
            });
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }
}
