package com.pharmio.controller;

import com.pharmio.dao.CategoryDAO;
import com.pharmio.dao.MedicineDAO;
import com.pharmio.model.Category;
import com.pharmio.model.Medicine;
import javafx.beans.property.SimpleStringProperty;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Controller for Medicine Management (UI-first stage with mock data).
 */
public class MedicineManagementController {

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> categoryFilter;
    @FXML
    private ComboBox<String> statusFilter;

    @FXML
    private Label selectionHintLabel;
    @FXML
    private Button detailsBtn;
    @FXML
    private Button updateBtn;
    @FXML
    private Button priceBtn;
    @FXML
    private Button toggleStatusBtn;
    @FXML
    private Button deleteBtn;

    @FXML
    private TableView<Medicine> medicineTable;
    @FXML
    private javafx.scene.control.Pagination pagination;
    @FXML
    private TableColumn<Medicine, String> idCol;
    @FXML
    private TableColumn<Medicine, String> codeCol;
    @FXML
    private TableColumn<Medicine, String> nameCol;
    @FXML
    private TableColumn<Medicine, String> categoryCol;
    @FXML
    private TableColumn<Medicine, String> brandCol;
    @FXML
    private TableColumn<Medicine, String> unitCol;
    @FXML
    private TableColumn<Medicine, String> importPriceCol;
    @FXML
    private TableColumn<Medicine, String> sellingPriceCol;
    @FXML
    private TableColumn<Medicine, String> rxCol;
    @FXML
    private TableColumn<Medicine, String> statusCol;

    private final ObservableList<Medicine> masterData = FXCollections.observableArrayList();
    private FilteredList<Medicine> filteredData;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private final Map<String, Integer> medicineCategoryMap = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        setupFilters();
        setupTable();
        loadMockData();
        setupSelectionListener();
    }

    private void loadMedicineCategories() {
        medicineCategoryMap.clear();
        try {
            for (Category c : new CategoryDAO().findAll()) {
                if ("Medicine".equalsIgnoreCase(c.getProductType())) {
                    medicineCategoryMap.put(c.getCategoryName(), Integer.parseInt(c.getCategoryId()));
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void setupFilters() {
        loadMedicineCategories();
        List<String> catNames = new ArrayList<>();
        catNames.add("All Categories");
        catNames.addAll(medicineCategoryMap.keySet());
        var categories = FXCollections.observableArrayList(catNames);
        com.pharmio.util.SearchableComboBox.makeSearchable(categoryFilter, categories, s -> s);
        categoryFilter.setValue("All Categories");

        statusFilter.setItems(FXCollections.observableArrayList("All Status", "Active", "Inactive"));
        statusFilter.setValue("All Status");

        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        categoryFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTable() {
        idCol.setCellValueFactory(c -> c.getValue().medicineIdProperty());
        codeCol.setCellValueFactory(c -> c.getValue().medicineCodeProperty());
        nameCol.setCellValueFactory(c -> c.getValue().medicineNameProperty());
        categoryCol.setCellValueFactory(c -> c.getValue().categoryProperty());
        brandCol.setCellValueFactory(c -> c.getValue().brandProperty());
        unitCol.setCellValueFactory(c -> c.getValue().unitProperty());
        importPriceCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().getImportPrice())));
        sellingPriceCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().getSellingPrice())));
        rxCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isPrescriptionRequired() ? "Yes" : "No"));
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
        com.pharmio.util.TablePaginationHelper.bind(medicineTable, pagination, filteredData,
                com.pharmio.util.TablePaginationHelper.DEFAULT_PAGE_SIZE);
    }

    private void loadMockData() {
        try {
            masterData.setAll(new MedicineDAO().findAll());
        } catch (Exception e) {
            masterData.clear();
        }
    }

    private void setupSelectionListener() {
        medicineTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            priceBtn.setDisable(!has);
            toggleStatusBtn.setDisable(!has);
            deleteBtn.setDisable(!has);
            if (has) {
                selectionHintLabel
                        .setText("Selected: " + newSel.getMedicineName() + " (" + newSel.getMedicineCode() + ")");
                toggleStatusBtn.setText("Active".equals(newSel.getStatus()) ? "Deactivate" : "Activate");
            } else {
                selectionHintLabel
                        .setText("Select a medicine to view details, update, manage price, or change status.");
            }
        });
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String cat = categoryFilter.getValue();
        String status = statusFilter.getValue();

        filteredData.setPredicate(med -> {
            boolean matchesQuery = query.isEmpty()
                    || med.getMedicineName().toLowerCase().contains(query)
                    || med.getMedicineCode().toLowerCase().contains(query);
            boolean matchesCat = "All Categories".equals(cat) || med.getCategory().equals(cat);
            boolean matchesStatus = "All Status".equals(status) || med.getStatus().equals(status);
            return matchesQuery && matchesCat && matchesStatus;
        });
    }

    @FXML
    private void handleCreateMedicine() {
        showMedicineFormDialog(null);
    }

    @FXML
    private void handleUpdateMedicine() {
        Medicine selected = medicineTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showMedicineFormDialog(selected);
        }
    }

    private void showMedicineFormDialog(Medicine existing) {
        boolean isEdit = existing != null;
        loadMedicineCategories();
        if (medicineCategoryMap.isEmpty()) {
            new Alert(Alert.AlertType.WARNING,
                    "No Medicine categories found in database. Please create a Medicine category first.",
                    ButtonType.OK).showAndWait();
            return;
        }

        String[] existingSafety = new String[]{"", ""};
        if (isEdit) {
            try {
                existingSafety = new MedicineDAO().findSafetyNotes(Integer.parseInt(existing.getMedicineId()));
            } catch (Exception ignored) {
            }
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Medicine" : "Create Medicine");
        dialog.setHeaderText(isEdit ? "Edit " + existing.getMedicineName() : "Enter new medicine information");

        ButtonType saveBtn = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField codeField = new TextField(isEdit ? existing.getMedicineCode() : "");
        TextField nameField = new TextField(isEdit ? existing.getMedicineName() : "");
        ComboBox<String> catBox = new ComboBox<>(FXCollections.observableArrayList(medicineCategoryMap.keySet()));
        String defaultCat = isEdit && medicineCategoryMap.containsKey(existing.getCategory())
                ? existing.getCategory()
                : medicineCategoryMap.keySet().iterator().next();
        catBox.setValue(defaultCat);
        TextField brandField = new TextField(isEdit ? existing.getBrand() : "");
        TextField ingredientsField = new TextField(isEdit ? existing.getActiveIngredients() : "");
        TextField unitField = new TextField(isEdit ? existing.getUnit() : "Box");
        TextField sellingField = new TextField(isEdit ? String.valueOf((long) existing.getSellingPrice()) : "0");
        TextField minStockField = new TextField(isEdit ? String.valueOf(existing.getMinStockLevel()) : "10");
        TextArea descArea = new TextArea(isEdit ? existing.getDescription() : "");
        descArea.setPrefRowCount(2);
        TextField contraField = new TextField(existingSafety[0]);
        contraField.setPromptText("e.g. Gastritis, Liver failure, Penicillin allergy...");
        TextField interactField = new TextField(existingSafety[1]);
        interactField.setPromptText("e.g. Warfarin, Aspirin, Simvastatin...");
        CheckBox rxCheck = new CheckBox("Prescription Required (Rx)");
        rxCheck.setSelected(isEdit && existing.isPrescriptionRequired());

        grid.add(new Label("Medicine Code (*):"), 0, 0);
        grid.add(codeField, 1, 0);
        grid.add(new Label("Medicine Name (*):"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Category (*):"), 0, 2);
        grid.add(catBox, 1, 2);
        grid.add(new Label("Brand:"), 0, 3);
        grid.add(brandField, 1, 3);
        grid.add(new Label("Active Ingredients:"), 0, 4);
        grid.add(ingredientsField, 1, 4);
        grid.add(new Label("Unit (*):"), 0, 5);
        grid.add(unitField, 1, 5);
        grid.add(new Label("Selling Price (VND) (*):"), 0, 6);
        grid.add(sellingField, 1, 6);
        grid.add(new Label("Min Stock Level:"), 0, 7);
        grid.add(minStockField, 1, 7);
        grid.add(new Label("Contraindications:"), 0, 8);
        grid.add(contraField, 1, 8);
        grid.add(new Label("Drug Interactions:"), 0, 9);
        grid.add(interactField, 1, 9);
        grid.add(new Label("Description:"), 0, 10);
        grid.add(descArea, 1, 10);
        grid.add(rxCheck, 1, 11);

        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String code = codeField.getText() == null ? "" : codeField.getText().trim();
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            String unit = unitField.getText() == null ? "" : unitField.getText().trim();
            String selectedCat = catBox.getValue();

            if (code.isEmpty() || name.isEmpty() || unit.isEmpty() || selectedCat == null) {
                new Alert(Alert.AlertType.WARNING,
                        "Please fill in all required fields: Medicine Code, Medicine Name, Category, and Unit.",
                        ButtonType.OK).showAndWait();
                event.consume();
                return;
            }

            double sell;
            int minStock;
            try {
                sell = Double.parseDouble(sellingField.getText().trim());
                minStock = Integer.parseInt(minStockField.getText().trim());
                if (sell < 0 || minStock < 0) {
                    throw new NumberFormatException();
                }
            } catch (Exception ex) {
                new Alert(Alert.AlertType.WARNING,
                        "Selling Price and Min Stock Level must be valid non-negative numbers.",
                        ButtonType.OK).showAndWait();
                event.consume();
                return;
            }

            int categoryId = medicineCategoryMap.get(selectedCat);
            try {
                MedicineDAO dao = new MedicineDAO();
                if (isEdit) {
                    dao.update(
                            Integer.parseInt(existing.getMedicineId()),
                            categoryId,
                            code,
                            name,
                            brandField.getText().trim(),
                            ingredientsField.getText().trim(),
                            unit,
                            sell,
                            minStock,
                            descArea.getText().trim(),
                            rxCheck.isSelected(),
                            contraField.getText().trim(),
                            interactField.getText().trim()
                    );
                } else {
                    dao.insert(
                            categoryId,
                            code,
                            name,
                            brandField.getText().trim(),
                            ingredientsField.getText().trim(),
                            unit,
                            sell,
                            minStock,
                            descArea.getText().trim(),
                            rxCheck.isSelected(),
                            contraField.getText().trim(),
                            interactField.getText().trim()
                    );
                }
                loadMockData();
                medicineTable.refresh();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR,
                        "Failed to save medicine to database:\n" + ex.getMessage(),
                        ButtonType.OK).showAndWait();
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    @FXML
    private void handleViewDetails() {
        Medicine m = medicineTable.getSelectionModel().getSelectedItem();
        if (m == null)
            return;

        String[] safety = new String[]{"", ""};
        try {
            safety = new MedicineDAO().findSafetyNotes(Integer.parseInt(m.getMedicineId()));
        } catch (Exception ignored) {
        }

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Medicine Details");
        details.setHeaderText(m.getMedicineName() + " (" + m.getMedicineCode() + ")");
        details.setContentText(
                "ID: " + m.getMedicineId() + "\n"
                        + "Category: " + m.getCategory() + "\n"
                        + "Brand: " + m.getBrand() + "\n"
                        + "Active Ingredients: " + m.getActiveIngredients() + "\n"
                        + "Unit: " + m.getUnit() + "\n"
                        + "Latest Import Price: " + formatVnd(m.getImportPrice()) + "\n"
                        + "Selling Price: " + formatVnd(m.getSellingPrice()) + "\n"
                        + "Min Stock Level: " + m.getMinStockLevel() + "\n"
                        + "Prescription Required: " + (m.isPrescriptionRequired() ? "Yes" : "No") + "\n"
                        + "Contraindications: " + (safety[0].isBlank() ? "None" : safety[0]) + "\n"
                        + "Drug Interactions: " + (safety[1].isBlank() ? "None" : safety[1]) + "\n"
                        + "Status: " + m.getStatus() + "\n"
                        + "Description: " + m.getDescription());
        details.showAndWait();
    }

    @FXML
    private void handleManagePrice() {
        Medicine m = medicineTable.getSelectionModel().getSelectedItem();
        if (m == null)
            return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Medicine Price Management");
        dialog.setHeaderText("Update selling price for " + m.getMedicineName());
        ButtonType updateType = new ButtonType("Update Price", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        Label importLbl = new Label(formatVnd(m.getImportPrice()));
        TextField sellingField = new TextField(String.valueOf((long) m.getSellingPrice()));

        grid.add(new Label("Current Import Price:"), 0, 0);
        grid.add(importLbl, 1, 0);
        grid.add(new Label("New Selling Price (VND):"), 0, 1);
        grid.add(sellingField, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().ifPresent(btn -> {
            if (btn == updateType) {
                try {
                    double newPrice = parseDoubleOrZero(sellingField.getText());
                    new MedicineDAO().updateSellingPrice(Integer.parseInt(m.getMedicineId()), newPrice);
                    m.setSellingPrice(newPrice);
                    medicineTable.refresh();
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to update price: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }

    @FXML
    private void handleToggleStatus() {
        Medicine m = medicineTable.getSelectionModel().getSelectedItem();
        if (m == null)
            return;

        String nextStatus = "Active".equals(m.getStatus()) ? "Inactive" : "Active";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Change status of " + m.getMedicineName() + " to " + nextStatus + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Confirm Status Change");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    new MedicineDAO().updateStatus(Integer.parseInt(m.getMedicineId()), "Active".equals(nextStatus));
                    m.setStatus(nextStatus);
                    medicineTable.refresh();
                    toggleStatusBtn.setText("Active".equals(nextStatus) ? "Deactivate" : "Activate");
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to update status: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }

    @FXML
    private void handleDeleteMedicine() {
        Medicine m = medicineTable.getSelectionModel().getSelectedItem();
        if (m == null) return;

        try {
            MedicineDAO dao = new MedicineDAO();
            int id = Integer.parseInt(m.getMedicineId());
            if (dao.hasReferences(id)) {
                Alert warn = new Alert(Alert.AlertType.WARNING,
                        "Cannot delete \"" + m.getMedicineName() + "\" because it is referenced by existing batches or prescriptions.",
                        ButtonType.OK);
                warn.setHeaderText("Deletion Prevented");
                warn.showAndWait();
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete medicine \"" + m.getMedicineName() + "\"?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("Confirm Deletion");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    try {
                        dao.delete(id);
                        masterData.remove(m);
                    } catch (Exception e) {
                        new Alert(Alert.AlertType.ERROR, "Failed to delete medicine: " + e.getMessage(), ButtonType.OK).showAndWait();
                    }
                }
            });
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    private String formatVnd(double amount) {
        return currencyFormat.format((long) amount) + " đ";
    }

    private double parseDoubleOrZero(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private int parseIntOrZero(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
