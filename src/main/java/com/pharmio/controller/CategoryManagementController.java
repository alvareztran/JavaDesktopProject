package com.pharmio.controller;

import com.pharmio.dao.CategoryDAO;
import com.pharmio.model.Category;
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
    private javafx.scene.control.Pagination pagination;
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
        typeFilter.setItems(FXCollections.observableArrayList("All Product Types", "Medicine", "DietarySupplement"));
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
        com.pharmio.util.TablePaginationHelper.bind(categoryTable, pagination, filteredData,
                com.pharmio.util.TablePaginationHelper.DEFAULT_PAGE_SIZE);
    }

    private void loadMockData() {
        try {
            masterData.setAll(new CategoryDAO().findAll());
        } catch (Exception e) {
            masterData.clear();
        }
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
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Category" : "Create Category");
        dialog.setHeaderText(isEdit ? "Edit category " + existing.getCategoryName() : "Enter new category details");

        ButtonType saveBtn = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(isEdit ? existing.getCategoryName() : "");
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("Medicine", "DietarySupplement"));
        typeBox.setValue(isEdit ? existing.getProductType() : "Medicine");
        TextArea descArea = new TextArea(isEdit ? existing.getDescription() : "");
        descArea.setPrefRowCount(3);

        grid.add(new Label("Category Name (*):"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Product Type (*):"), 0, 1);
        grid.add(typeBox, 1, 1);
        grid.add(new Label("Description:"), 0, 2);
        grid.add(descArea, 1, 2);

        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            String type = typeBox.getValue();
            String desc = descArea.getText() == null ? "" : descArea.getText().trim();
            if (name.isEmpty() || type == null) {
                new Alert(Alert.AlertType.WARNING, "Category Name and Product Type are required.", ButtonType.OK).showAndWait();
                event.consume();
                return;
            }
            try {
                CategoryDAO dao = new CategoryDAO();
                if (isEdit) {
                    dao.update(Integer.parseInt(existing.getCategoryId()), name, type, desc);
                } else {
                    dao.insert(name, type, desc);
                }
                loadMockData();
                categoryTable.refresh();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Failed to save category:\n" + ex.getMessage(), ButtonType.OK).showAndWait();
                event.consume();
            }
        });

        dialog.showAndWait();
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
                try {
                    new CategoryDAO().delete(Integer.parseInt(c.getCategoryId()));
                    masterData.remove(c);
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to delete category: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }
}
