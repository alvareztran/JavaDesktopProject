package com.pharmio.controller;

import com.pharmio.dao.SupplierDAO;
import com.pharmio.model.Supplier;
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
    private Button deleteBtn;

    @FXML
    private TableView<Supplier> supplierTable;
    @FXML
    private javafx.scene.control.Pagination pagination;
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
        com.pharmio.util.TablePaginationHelper.bind(supplierTable, pagination, filteredData,
                com.pharmio.util.TablePaginationHelper.DEFAULT_PAGE_SIZE);
    }

    private void loadMockData() {
        try {
            masterData.setAll(new SupplierDAO().findAll());
        } catch (Exception e) {
            masterData.clear();
        }
    }

    private void setupSelectionListener() {
        supplierTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            toggleStatusBtn.setDisable(!has);
            deleteBtn.setDisable(!has);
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
        Dialog<ButtonType> dialog = new Dialog<>();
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

        grid.add(new Label("Supplier Name (*):"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Contact Person:"), 0, 1);
        grid.add(contactField, 1, 1);
        grid.add(new Label("Phone Number (*):"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Email:"), 0, 3);
        grid.add(emailField, 1, 3);
        grid.add(new Label("Address:"), 0, 4);
        grid.add(addressField, 1, 4);
        grid.add(new Label("Status:"), 0, 5);
        grid.add(statusBox, 1, 5);

        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
            if (name.isEmpty() || phone.isEmpty()) {
                new Alert(Alert.AlertType.WARNING, "Supplier Name and Phone Number are required.", ButtonType.OK).showAndWait();
                event.consume();
                return;
            }
            boolean active = "Active".equals(statusBox.getValue());
            try {
                SupplierDAO dao = new SupplierDAO();
                if (isEdit) {
                    dao.update(
                            Integer.parseInt(existing.getSupplierId()),
                            name,
                            contactField.getText().trim(),
                            phone,
                            emailField.getText().trim(),
                            addressField.getText().trim(),
                            active
                    );
                } else {
                    dao.insert(
                            name,
                            contactField.getText().trim(),
                            phone,
                            emailField.getText().trim(),
                            addressField.getText().trim(),
                            active
                    );
                }
                loadMockData();
                supplierTable.refresh();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Failed to save supplier:\n" + ex.getMessage(), ButtonType.OK).showAndWait();
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    @FXML
    private void handleViewDetails() {
        Supplier s = supplierTable.getSelectionModel().getSelectedItem();
        if (s == null)
            return;

        List<String> supplied = List.of();
        try {
            supplied = new SupplierDAO().findSuppliedProducts(Integer.parseInt(s.getSupplierId()));
        } catch (Exception ignored) {
        }
        String productsText = supplied.isEmpty()
                ? "No import history recorded yet."
                : String.join("\n• ", supplied);
        if (!supplied.isEmpty()) {
            productsText = "• " + productsText;
        }

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Supplier Details");
        details.setHeaderText(s.getSupplierName() + " (ID: " + s.getSupplierId() + ")");
        details.setContentText(
                "Contact Person: " + s.getContactPerson() + "\n"
                        + "Phone Number: " + s.getPhoneNumber() + "\n"
                        + "Email: " + s.getEmail() + "\n"
                        + "Address: " + s.getAddress() + "\n"
                        + "Status: " + s.getStatus() + "\n\n"
                        + "Supplied Products (from Warehouse Imports):\n" + productsText);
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
                try {
                    new SupplierDAO().updateStatus(Integer.parseInt(s.getSupplierId()), "Active".equals(nextStatus));
                    s.setStatus(nextStatus);
                    supplierTable.refresh();
                    toggleStatusBtn.setText("Active".equals(nextStatus) ? "Deactivate" : "Activate");
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to update status: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }

    @FXML
    private void handleDeleteSupplier() {
        Supplier s = supplierTable.getSelectionModel().getSelectedItem();
        if (s == null) return;

        try {
            SupplierDAO dao = new SupplierDAO();
            int id = Integer.parseInt(s.getSupplierId());
            if (dao.hasImportReceipts(id)) {
                Alert warn = new Alert(Alert.AlertType.WARNING,
                        "Cannot delete \"" + s.getSupplierName() + "\" because it is referenced by existing import receipts.",
                        ButtonType.OK);
                warn.setHeaderText("Deletion Prevented");
                warn.showAndWait();
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete supplier \"" + s.getSupplierName() + "\"?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("Confirm Deletion");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    try {
                        dao.delete(id);
                        masterData.remove(s);
                    } catch (Exception e) {
                        new Alert(Alert.AlertType.ERROR, "Failed to delete supplier: " + e.getMessage(), ButtonType.OK).showAndWait();
                    }
                }
            });
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }
}
