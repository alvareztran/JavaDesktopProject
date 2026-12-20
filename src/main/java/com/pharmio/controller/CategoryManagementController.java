package com.pharmio.controller;

import com.pharmio.model.Category;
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
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Controller for Medicine Category Management (UI-first stage with mock data).
 */
public class CategoryManagementController {

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> typeFilter;

    @FXML
    private Label selectionHintLabel;
    @FXML
    private Button detailsBtn;
    @FXML
    private Button updateBtn;
    @FXML
    private Button deleteBtn;

    @FXML
    private TableView<Category> categoryTable;
    @FXML
    private TableColumn<Category, String> idCol;
    @FXML
    private TableColumn<Category, String> nameCol;
    @FXML
    private TableColumn<Category, String> typeCol;
    @FXML
    private TableColumn<Category, Number> productsCol;
    @FXML
    private TableColumn<Category, String> descCol;
    @FXML
    private TableColumn<Category, String> createdCol;

    private final ObservableList<Category> masterData = FXCollections.observableArrayList();
    private FilteredList<Category> filteredData;

    @FXML
    public void initialize() {
        setupFilters();
        setupTable();
        loadMockData();
        setupSelectionListener();
    }

    private void setupFilters() {
        typeFilter.setItems(FXCollections.observableArrayList("All Product Types", "MEDICINE", "DIETARY_SUPPLEMENT"));
        typeFilter.setValue("All Product Types");

        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        typeFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTable() {
        idCol.setCellValueFactory(c -> c.getValue().categoryIdProperty());
        nameCol.setCellValueFactory(c -> c.getValue().categoryNameProperty());
        typeCol.setCellValueFactory(c -> c.getValue().productTypeProperty());
        productsCol.setCellValueFactory(c -> c.getValue().productCountProperty());
        descCol.setCellValueFactory(c -> c.getValue().descriptionProperty());
        createdCol.setCellValueFactory(c -> c.getValue().createdDateProperty());

        filteredData = new FilteredList<>(masterData, p -> true);
        categoryTable.setItems(filteredData);
    }

    private void loadMockData() {
        masterData.setAll(
                new Category("CAT-001", "Pain Relief", "MEDICINE", "Analgesics and antipyretics", "2025-01-10", 12),
                new Category("CAT-002", "Antibiotics", "MEDICINE", "Prescription antibacterial medicines", "2025-01-12",
                        8),
                new Category("CAT-003", "Cardiovascular", "MEDICINE", "Blood pressure and heart medications",
                        "2025-01-15", 6),
                new Category("CAT-004", "Vitamins & Minerals", "DIETARY_SUPPLEMENT",
                        "Daily vitamin and mineral supplements", "2025-02-01", 15),
                new Category("CAT-005", "Digestive Health", "DIETARY_SUPPLEMENT", "Probiotics and digestive enzymes",
                        "2025-02-10", 0));
    }

    private void setupSelectionListener() {
        categoryTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            deleteBtn.setDisable(!has);
            selectionHintLabel.setText(has
                    ? "Selected: " + newSel.getCategoryName() + " (" + newSel.getProductType() + ")"
                    : "Select a category to view details, update, or delete.");
        });
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String type = typeFilter.getValue();

        filteredData.setPredicate(cat -> {
            boolean matchesQuery = query.isEmpty()
                    || cat.getCategoryName().toLowerCase().contains(query)
                    || cat.getDescription().toLowerCase().contains(query);
            boolean matchesType = "All Product Types".equals(type) || cat.getProductType().equals(type);
            return matchesQuery && matchesType;
        });
    }

    @FXML
    private void handleCreateCategory() {
        showCategoryFormDialog(null);
    }

    @FXML
    private void handleUpdateCategory() {
        Category selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showCategoryFormDialog(selected);
        }
    }

    private void showCategoryFormDialog(Category existing) {
        boolean isEdit = existing != null;
        Dialog<Category> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Category" : "Create Category");
        dialog.setHeaderText(isEdit ? "Edit category " + existing.getCategoryName() : "Enter new category details");

        ButtonType saveBtn = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(isEdit ? existing.getCategoryName() : "");
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("MEDICINE", "DIETARY_SUPPLEMENT"));
        typeBox.setValue(isEdit ? existing.getProductType() : "MEDICINE");
        TextArea descArea = new TextArea(isEdit ? existing.getDescription() : "");
        descArea.setPrefRowCount(3);

        grid.add(new Label("Category Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Product Type:"), 0, 1);
        grid.add(typeBox, 1, 1);
        grid.add(new Label("Description:"), 0, 2);
        grid.add(descArea, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                if (isEdit) {
                    existing.setCategoryName(nameField.getText().trim());
                    existing.setProductType(typeBox.getValue());
                    existing.setDescription(descArea.getText().trim());
                    return existing;
                } else {
                    String nextId = String.format("CAT-%03d", masterData.size() + 1);
                    return new Category(nextId, nameField.getText().trim(), typeBox.getValue(),
                            descArea.getText().trim(), LocalDate.now().toString(), 0);
                }
            }
            return null;
        });

        Optional<Category> res = dialog.showAndWait();
        res.ifPresent(cat -> {
            if (!isEdit)
                masterData.add(cat);
            categoryTable.refresh();
        });
    }

    @FXML
    private void handleViewDetails() {
        Category c = categoryTable.getSelectionModel().getSelectedItem();
        if (c == null)
            return;

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Category Details");
        details.setHeaderText(c.getCategoryName() + " (" + c.getCategoryId() + ")");
        details.setContentText(
                "Product Type: " + c.getProductType() + "\n"
                        + "Associated Products: " + c.getProductCount() + "\n"
                        + "Created Date: " + c.getCreatedDate() + "\n"
                        + "Description: " + c.getDescription());
        details.showAndWait();
    }

    @FXML
    private void handleDeleteCategory() {
        Category c = categoryTable.getSelectionModel().getSelectedItem();
        if (c == null)
            return;

        if (c.getProductCount() > 0) {
            Alert warn = new Alert(Alert.AlertType.WARNING,
                    "Cannot delete \"" + c.getCategoryName() + "\" because it is associated with "
                            + c.getProductCount() + " existing product(s).",
                    ButtonType.OK);
            warn.setHeaderText("Deletion Prevented");
            warn.showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete category \"" + c.getCategoryName() + "\"?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Confirm Deletion");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                masterData.remove(c);
            }
        });
    }
}
