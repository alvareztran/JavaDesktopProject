package com.pharmio.controller;

import com.pharmio.model.Supplier;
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
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.util.List;
import java.util.Optional;

/**
 * Controller for Supplier Management (UI-first stage with mock data).
 */
public class SupplierManagementController {

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> statusFilter;

    @FXML
    private Label selectionHintLabel;
    @FXML
    private Button detailsBtn;
    @FXML
    private Button updateBtn;
    @FXML
    private Button toggleStatusBtn;

    @FXML
    private TableView<Supplier> supplierTable;
    @FXML
    private TableColumn<Supplier, String> idCol;
    @FXML
    private TableColumn<Supplier, String> nameCol;
    @FXML
    private TableColumn<Supplier, String> contactCol;
    @FXML
    private TableColumn<Supplier, String> phoneCol;
    @FXML
    private TableColumn<Supplier, String> emailCol;
    @FXML
    private TableColumn<Supplier, String> addressCol;
    @FXML
    private TableColumn<Supplier, String> statusCol;

    private final ObservableList<Supplier> masterData = FXCollections.observableArrayList();
    private FilteredList<Supplier> filteredData;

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

        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTable() {
        idCol.setCellValueFactory(c -> c.getValue().supplierIdProperty());
        nameCol.setCellValueFactory(c -> c.getValue().supplierNameProperty());
        contactCol.setCellValueFactory(c -> c.getValue().contactPersonProperty());
        phoneCol.setCellValueFactory(c -> c.getValue().phoneNumberProperty());
        emailCol.setCellValueFactory(c -> c.getValue().emailProperty());
        addressCol.setCellValueFactory(c -> c.getValue().addressProperty());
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
        supplierTable.setItems(filteredData);
    }

    private void loadMockData() {
        masterData.setAll(
                new Supplier("SUP-001", "DHG Pharma", "Nguyen Minh Tuan", "02923891433",
                        "sales@dhgpharma.com.vn", "288 Nguyen Van Cu, Ninh Kieu, Can Tho", "Active",
                        List.of("Paracetamol 500mg", "Omeprazole 20mg")),
                new Supplier("SUP-002", "Imexpharm", "Tran Thi Ngoc", "02773851941",
                        "contact@imexpharm.com", "04 Đường 30/4, Cao Lanh, Dong Thap", "Active",
                        List.of("Amoxicillin 500mg")),
                new Supplier("SUP-003", "Sanofi Vietnam", "Le Quoc Huy", "02838298526",
                        "vn.support@sanofi.com", "10 Ham Nghi, District 1, HCMC", "Active",
                        List.of("Cetirizine 10mg")),
                new Supplier("SUP-004", "Stada Vietnam", "Pham Van Khanh", "02743767241",
                        "info@stada.com.vn", "40 Dai lo Tu Do, Binh Duong", "Inactive",
                        List.of("Amlodipine 5mg")));
    }

    private void setupSelectionListener() {
        supplierTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            toggleStatusBtn.setDisable(!has);
            if (has) {
                selectionHintLabel
                        .setText("Selected: " + newSel.getSupplierName() + " (" + newSel.getSupplierId() + ")");
                toggleStatusBtn.setText("Active".equals(newSel.getStatus()) ? "Deactivate" : "Activate");
            } else {
                selectionHintLabel.setText("Select a supplier to view details, update, or change status.");
            }
        });
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();

        filteredData.setPredicate(sup -> {
            boolean matchesQuery = query.isEmpty()
                    || sup.getSupplierName().toLowerCase().contains(query)
                    || sup.getContactPerson().toLowerCase().contains(query)
                    || sup.getPhoneNumber().toLowerCase().contains(query);
            boolean matchesStatus = "All Status".equals(status) || sup.getStatus().equals(status);
            return matchesQuery && matchesStatus;
        });
    }

    @FXML
    private void handleCreateSupplier() {
        showSupplierFormDialog(null);
    }

    @FXML
    private void handleUpdateSupplier() {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showSupplierFormDialog(selected);
        }
    }

    private void showSupplierFormDialog(Supplier existing) {
        boolean isEdit = existing != null;
        Dialog<Supplier> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Supplier" : "Create Supplier");
        dialog.setHeaderText(isEdit ? "Edit " + existing.getSupplierName() : "Enter new supplier details");

        ButtonType saveBtn = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(isEdit ? existing.getSupplierName() : "");
        TextField contactField = new TextField(isEdit ? existing.getContactPerson() : "");
        TextField phoneField = new TextField(isEdit ? existing.getPhoneNumber() : "");
        TextField emailField = new TextField(isEdit ? existing.getEmail() : "");
        TextField addressField = new TextField(isEdit ? existing.getAddress() : "");
        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("Active", "Inactive"));
        statusBox.setValue(isEdit ? existing.getStatus() : "Active");

        grid.add(new Label("Supplier Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Contact Person:"), 0, 1);
        grid.add(contactField, 1, 1);
        grid.add(new Label("Phone Number:"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Email:"), 0, 3);
        grid.add(emailField, 1, 3);
        grid.add(new Label("Address:"), 0, 4);
        grid.add(addressField, 1, 4);
        grid.add(new Label("Status:"), 0, 5);
        grid.add(statusBox, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                if (isEdit) {
                    existing.setSupplierName(nameField.getText().trim());
                    existing.setContactPerson(contactField.getText().trim());
                    existing.setPhoneNumber(phoneField.getText().trim());
                    existing.setEmail(emailField.getText().trim());
                    existing.setAddress(addressField.getText().trim());
                    existing.setStatus(statusBox.getValue());
                    return existing;
                } else {
                    String nextId = String.format("SUP-%03d", masterData.size() + 1);
                    return new Supplier(nextId, nameField.getText().trim(), contactField.getText().trim(),
                            phoneField.getText().trim(), emailField.getText().trim(), addressField.getText().trim(),
                            statusBox.getValue(), List.of());
                }
            }
            return null;
        });

        Optional<Supplier> res = dialog.showAndWait();
        res.ifPresent(sup -> {
            if (!isEdit)
                masterData.add(sup);
            supplierTable.refresh();
        });
    }

    @FXML
    private void handleViewDetails() {
        Supplier s = supplierTable.getSelectionModel().getSelectedItem();
        if (s == null)
            return;

        String productsText = s.getSuppliedProducts().isEmpty()
                ? "No import history recorded yet."
                : String.join(", ", s.getSuppliedProducts());

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Supplier Details");
        details.setHeaderText(s.getSupplierName() + " (" + s.getSupplierId() + ")");
        details.setContentText(
                "Contact Person: " + s.getContactPerson() + "\n"
                        + "Phone Number: " + s.getPhoneNumber() + "\n"
                        + "Email: " + s.getEmail() + "\n"
                        + "Address: " + s.getAddress() + "\n"
                        + "Status: " + s.getStatus() + "\n\n"
                        + "Supplied Products (from Import History):\n" + productsText);
        details.showAndWait();
    }

    @FXML
    private void handleToggleStatus() {
        Supplier s = supplierTable.getSelectionModel().getSelectedItem();
        if (s == null)
            return;

        String nextStatus = "Active".equals(s.getStatus()) ? "Inactive" : "Active";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Change status of " + s.getSupplierName() + " to " + nextStatus + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Confirm Status Change");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                s.setStatus(nextStatus);
                supplierTable.refresh();
                toggleStatusBtn.setText("Active".equals(nextStatus) ? "Deactivate" : "Activate");
            }
        });
    }
}
