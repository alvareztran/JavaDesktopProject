package com.pharmio.controller;

import com.pharmio.dao.CategoryDAO;
import com.pharmio.dao.DietarySupplementDAO;
import com.pharmio.model.Category;
import com.pharmio.model.DietarySupplementItem;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.text.NumberFormat;
import java.util.*;

/**
 * Controller for Dietary Supplement Management in Admin.
 * Synchronizes directly with Category (DietarySupplement), Batch stock, ImportDetail pricing, and Pharmacist POS.
 */
public class DietarySupplementManagementController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> approvalFilter;
    @FXML private ComboBox<String> statusFilter;

    @FXML private Label selectionHintLabel;
    @FXML private Button detailsBtn;
    @FXML private Button updateBtn;
    @FXML private Button priceBtn;
    @FXML private Button approvalBtn;
    @FXML private Button toggleStatusBtn;
    @FXML private Button deleteBtn;

    @FXML private TableView<DietarySupplementItem> supplementTable;
    @FXML private Pagination pagination;
    @FXML private TableColumn<DietarySupplementItem, String> idCol;
    @FXML private TableColumn<DietarySupplementItem, String> codeCol;
    @FXML private TableColumn<DietarySupplementItem, String> nameCol;
    @FXML private TableColumn<DietarySupplementItem, String> categoryCol;
    @FXML private TableColumn<DietarySupplementItem, String> brandCol;
    @FXML private TableColumn<DietarySupplementItem, String> unitCol;
    @FXML private TableColumn<DietarySupplementItem, Number> stockCol;
    @FXML private TableColumn<DietarySupplementItem, String> sellingPriceCol;
    @FXML private TableColumn<DietarySupplementItem, String> approvalCol;
    @FXML private TableColumn<DietarySupplementItem, String> statusCol;

    private final ObservableList<DietarySupplementItem> masterData = FXCollections.observableArrayList();
    private FilteredList<DietarySupplementItem> filteredData;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private final Map<String, Integer> supplementCategoryMap = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        setupFilters();
        setupTable();
        loadData();
        setupSelectionListener();
    }

    private void loadSupplementCategories() {
        supplementCategoryMap.clear();
        try {
            for (Category c : new CategoryDAO().findAll()) {
                if ("DietarySupplement".equalsIgnoreCase(c.getProductType())) {
                    supplementCategoryMap.put(c.getCategoryName(), Integer.parseInt(c.getCategoryId()));
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void setupFilters() {
        loadSupplementCategories();
        List<String> catNames = new ArrayList<>();
        catNames.add("All Categories");
        catNames.addAll(supplementCategoryMap.keySet());
        var categories = FXCollections.observableArrayList(catNames);
        com.pharmio.util.SearchableComboBox.makeSearchable(categoryFilter, categories, s -> s);
        categoryFilter.setValue("All Categories");

        approvalFilter.setItems(FXCollections.observableArrayList("All Approval", "Approved", "Pending", "Rejected"));
        approvalFilter.setValue("All Approval");

        statusFilter.setItems(FXCollections.observableArrayList("All Status", "Active", "Inactive"));
        statusFilter.setValue("All Status");

        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        categoryFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        approvalFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTable() {
        idCol.setCellValueFactory(c -> c.getValue().supplementIdProperty());
        codeCol.setCellValueFactory(c -> c.getValue().supplementCodeProperty());
        nameCol.setCellValueFactory(c -> c.getValue().supplementNameProperty());
        categoryCol.setCellValueFactory(c -> c.getValue().categoryProperty());
        brandCol.setCellValueFactory(c -> c.getValue().brandProperty());
        unitCol.setCellValueFactory(c -> c.getValue().unitProperty());
        stockCol.setCellValueFactory(c -> c.getValue().stockQtyProperty());
        stockCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    int qty = item.intValue();
                    setText(String.valueOf(qty));
                    setStyle(qty <= 0
                            ? "-fx-text-fill: #EF4444; -fx-font-weight: bold;"
                            : "-fx-text-fill: #1E293B; -fx-font-weight: bold;");
                }
            }
        });
        sellingPriceCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().getSellingPrice())));

        approvalCol.setCellValueFactory(c -> c.getValue().approvalStatusProperty());
        approvalCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    String color = switch (item) {
                        case "Approved" -> "#22A06B";
                        case "Pending" -> "#D97706";
                        default -> "#EF4444";
                    };
                    setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
                }
            }
        });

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
        com.pharmio.util.TablePaginationHelper.bind(supplementTable, pagination, filteredData,
                com.pharmio.util.TablePaginationHelper.DEFAULT_PAGE_SIZE);
    }

    private void loadData() {
        try {
            masterData.setAll(new DietarySupplementDAO().findAll());
        } catch (Exception e) {
            masterData.clear();
        }
    }

    private void setupSelectionListener() {
        supplementTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            priceBtn.setDisable(!has);
            approvalBtn.setDisable(!has);
            toggleStatusBtn.setDisable(!has);
            deleteBtn.setDisable(!has);
            if (has) {
                selectionHintLabel.setText("Selected: " + newSel.getSupplementName()
                        + " (" + newSel.getSupplementCode() + ") — " + newSel.getApprovalStatus());
                toggleStatusBtn.setText("Active".equals(newSel.getStatus()) ? "Deactivate" : "Activate");
            } else {
                selectionHintLabel.setText("Select a dietary supplement to view details, update, manage price, or change approval/status.");
            }
        });
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String cat = categoryFilter.getValue();
        String approval = approvalFilter.getValue();
        String status = statusFilter.getValue();

        filteredData.setPredicate(item -> {
            boolean matchesQuery = query.isEmpty()
                    || item.getSupplementName().toLowerCase(Locale.ROOT).contains(query)
                    || item.getSupplementCode().toLowerCase(Locale.ROOT).contains(query)
                    || item.getBrand().toLowerCase(Locale.ROOT).contains(query)
                    || item.getTargetUsers().toLowerCase(Locale.ROOT).contains(query);
            boolean matchesCat = cat == null || "All Categories".equals(cat) || item.getCategory().equals(cat);
            boolean matchesApproval = approval == null || "All Approval".equals(approval) || item.getApprovalStatus().equals(approval);
            boolean matchesStatus = status == null || "All Status".equals(status) || item.getStatus().equals(status);
            return matchesQuery && matchesCat && matchesApproval && matchesStatus;
        });
    }

    @FXML
    private void handleCreateSupplement() {
        showSupplementFormDialog(null);
    }

    @FXML
    private void handleUpdateSupplement() {
        DietarySupplementItem selected = supplementTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showSupplementFormDialog(selected);
        }
    }

    private void showSupplementFormDialog(DietarySupplementItem existing) {
        boolean isEdit = existing != null;
        loadSupplementCategories();
        if (supplementCategoryMap.isEmpty()) {
            new Alert(Alert.AlertType.WARNING,
                    "No Dietary Supplement categories found in database. Please create a category with Product Type 'DietarySupplement' first.",
                    ButtonType.OK).showAndWait();
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Dietary Supplement" : "Add Dietary Supplement");
        dialog.setHeaderText(isEdit ? "Edit " + existing.getSupplementName() : "Enter new dietary supplement information");

        ButtonType saveBtn = new ButtonType(isEdit ? "Save Changes" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(18));

        TextField codeField = new TextField(isEdit ? existing.getSupplementCode() : "");
        codeField.setPrefWidth(280);
        TextField nameField = new TextField(isEdit ? existing.getSupplementName() : "");
        ComboBox<String> catBox = new ComboBox<>(FXCollections.observableArrayList(supplementCategoryMap.keySet()));
        String defaultCat = isEdit && supplementCategoryMap.containsKey(existing.getCategory())
                ? existing.getCategory()
                : supplementCategoryMap.keySet().iterator().next();
        catBox.setValue(defaultCat);
        catBox.setMaxWidth(Double.MAX_VALUE);

        TextField brandField = new TextField(isEdit ? existing.getBrand() : "");
        TextField unitField = new TextField(isEdit ? existing.getUnit() : "Bottle");
        TextField sellingField = new TextField(isEdit ? String.valueOf((long) existing.getSellingPrice()) : "0");
        TextField minStockField = new TextField(isEdit ? String.valueOf(existing.getMinStockLevel()) : "10");

        TextArea benefitsArea = new TextArea(isEdit ? existing.getHealthBenefits() : "");
        benefitsArea.setPrefRowCount(2);
        benefitsArea.setPromptText("e.g. Supports immune health, antioxidant protection...");

        TextField targetUsersField = new TextField(isEdit ? existing.getTargetUsers() : "");
        targetUsersField.setPromptText("e.g. Adults, Children over 6, Seniors...");

        TextField dosageField = new TextField(isEdit ? existing.getRecommendedDosage() : "");
        dosageField.setPromptText("e.g. 1 tablet daily after meal");

        TextArea warningsArea = new TextArea(isEdit ? existing.getUsageWarnings() : "");
        warningsArea.setPrefRowCount(2);
        warningsArea.setPromptText("Optional safety warnings or precautions...");

        ComboBox<String> approvalBox = new ComboBox<>(FXCollections.observableArrayList("Approved", "Pending", "Rejected"));
        approvalBox.setValue(isEdit ? existing.getApprovalStatus() : "Approved");
        approvalBox.setMaxWidth(Double.MAX_VALUE);

        grid.add(new Label("Supplement Code (*):"), 0, 0);
        grid.add(codeField, 1, 0);
        grid.add(new Label("Supplement Name (*):"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Category (*):"), 0, 2);
        grid.add(catBox, 1, 2);
        grid.add(new Label("Brand:"), 0, 3);
        grid.add(brandField, 1, 3);
        grid.add(new Label("Unit (*):"), 0, 4);
        grid.add(unitField, 1, 4);
        grid.add(new Label("Selling Price (VND) (*):"), 0, 5);
        grid.add(sellingField, 1, 5);
        grid.add(new Label("Min Stock Level:"), 0, 6);
        grid.add(minStockField, 1, 6);
        grid.add(new Label("Health Benefits (*):"), 0, 7);
        grid.add(benefitsArea, 1, 7);
        grid.add(new Label("Target Users (*):"), 0, 8);
        grid.add(targetUsersField, 1, 8);
        grid.add(new Label("Recommended Dosage (*):"), 0, 9);
        grid.add(dosageField, 1, 9);
        grid.add(new Label("Usage Warnings:"), 0, 10);
        grid.add(warningsArea, 1, 10);
        grid.add(new Label("Approval Status (*):"), 0, 11);
        grid.add(approvalBox, 1, 11);

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(520);
        scrollPane.setStyle("-fx-background-color: transparent;");
        dialog.getDialogPane().setContent(scrollPane);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            String code = codeField.getText() == null ? "" : codeField.getText().trim();
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            String unit = unitField.getText() == null ? "" : unitField.getText().trim();
            String benefits = benefitsArea.getText() == null ? "" : benefitsArea.getText().trim();
            String target = targetUsersField.getText() == null ? "" : targetUsersField.getText().trim();
            String dosage = dosageField.getText() == null ? "" : dosageField.getText().trim();
            String selectedCat = catBox.getValue();

            if (code.isEmpty() || name.isEmpty() || unit.isEmpty() || selectedCat == null
                    || benefits.isEmpty() || target.isEmpty() || dosage.isEmpty()) {
                new Alert(Alert.AlertType.WARNING,
                        "Please fill in all required fields (*): Code, Name, Category, Unit, Health Benefits, Target Users, and Recommended Dosage.",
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

            int categoryId = supplementCategoryMap.get(selectedCat);
            try {
                DietarySupplementDAO dao = new DietarySupplementDAO();
                if (isEdit) {
                    dao.update(
                            Integer.parseInt(existing.getSupplementId()),
                            categoryId,
                            code,
                            name,
                            brandField.getText().trim(),
                            unit,
                            sell,
                            minStock,
                            benefits,
                            target,
                            dosage,
                            warningsArea.getText().trim(),
                            approvalBox.getValue()
                    );
                } else {
                    dao.insert(
                            categoryId,
                            code,
                            name,
                            brandField.getText().trim(),
                            unit,
                            sell,
                            minStock,
                            benefits,
                            target,
                            dosage,
                            warningsArea.getText().trim(),
                            approvalBox.getValue()
                    );
                }
                loadData();
                supplementTable.refresh();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR,
                        "Failed to save dietary supplement to database:\n" + ex.getMessage(),
                        ButtonType.OK).showAndWait();
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    @FXML
    private void handleViewDetails() {
        DietarySupplementItem s = supplementTable.getSelectionModel().getSelectedItem();
        if (s == null) return;

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Dietary Supplement Details");
        details.setHeaderText(s.getSupplementName() + " (" + s.getSupplementCode() + ")");
        details.setContentText(
                "ID: " + s.getSupplementId() + "\n"
                        + "Category: " + s.getCategory() + "\n"
                        + "Brand: " + (s.getBrand().isBlank() ? "—" : s.getBrand()) + "\n"
                        + "Unit: " + s.getUnit() + "\n"
                        + "In Stock: " + s.getStockQty() + " (Min Stock: " + s.getMinStockLevel() + ")\n"
                        + "Latest Import Price: " + formatVnd(s.getImportPrice()) + "\n"
                        + "Selling Price: " + formatVnd(s.getSellingPrice()) + "\n"
                        + "Approval Status: " + s.getApprovalStatus() + "\n"
                        + "Status: " + s.getStatus() + "\n\n"
                        + "Health Benefits: " + s.getHealthBenefits() + "\n"
                        + "Target Users: " + s.getTargetUsers() + "\n"
                        + "Recommended Dosage: " + s.getRecommendedDosage() + "\n"
                        + "Usage Warnings: " + (s.getUsageWarnings().isBlank() ? "None" : s.getUsageWarnings())
        );
        details.showAndWait();
    }

    @FXML
    private void handleManagePrice() {
        DietarySupplementItem s = supplementTable.getSelectionModel().getSelectedItem();
        if (s == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Supplement Price Management");
        dialog.setHeaderText("Update selling price for " + s.getSupplementName());
        ButtonType updateType = new ButtonType("Update Price", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        Label importLbl = new Label(formatVnd(s.getImportPrice()));
        TextField sellingField = new TextField(String.valueOf((long) s.getSellingPrice()));

        grid.add(new Label("Latest Import Price:"), 0, 0);
        grid.add(importLbl, 1, 0);
        grid.add(new Label("New Selling Price (VND):"), 0, 1);
        grid.add(sellingField, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().ifPresent(btn -> {
            if (btn == updateType) {
                try {
                    double newPrice = Double.parseDouble(sellingField.getText().trim());
                    if (newPrice < 0) throw new NumberFormatException();
                    new DietarySupplementDAO().updateSellingPrice(Integer.parseInt(s.getSupplementId()), newPrice);
                    s.setSellingPrice(newPrice);
                    supplementTable.refresh();
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to update price: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }

    @FXML
    private void handleChangeApproval() {
        DietarySupplementItem s = supplementTable.getSelectionModel().getSelectedItem();
        if (s == null) return;

        ChoiceDialog<String> dialog = new ChoiceDialog<>(s.getApprovalStatus(), "Approved", "Pending", "Rejected");
        dialog.setTitle("Approval Status");
        dialog.setHeaderText("Update approval status for " + s.getSupplementName());
        dialog.setContentText("Approval Status (only 'Approved' items appear on Pharmacist POS):");

        dialog.showAndWait().ifPresent(newApproval -> {
            if (!newApproval.equals(s.getApprovalStatus())) {
                try {
                    new DietarySupplementDAO().updateApprovalStatus(Integer.parseInt(s.getSupplementId()), newApproval);
                    s.setApprovalStatus(newApproval);
                    supplementTable.refresh();
                    selectionHintLabel.setText("Selected: " + s.getSupplementName()
                            + " (" + s.getSupplementCode() + ") — " + newApproval);
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to update approval status: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }

    @FXML
    private void handleToggleStatus() {
        DietarySupplementItem s = supplementTable.getSelectionModel().getSelectedItem();
        if (s == null) return;

        String nextStatus = "Active".equals(s.getStatus()) ? "Inactive" : "Active";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Change status of " + s.getSupplementName() + " to " + nextStatus + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Confirm Status Change");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    new DietarySupplementDAO().updateStatus(Integer.parseInt(s.getSupplementId()), "Active".equals(nextStatus));
                    s.setStatus(nextStatus);
                    supplementTable.refresh();
                    toggleStatusBtn.setText("Active".equals(nextStatus) ? "Deactivate" : "Activate");
                } catch (Exception e) {
                    new Alert(Alert.AlertType.ERROR, "Failed to update status: " + e.getMessage(), ButtonType.OK).showAndWait();
                }
            }
        });
    }

    @FXML
    private void handleDeleteSupplement() {
        DietarySupplementItem s = supplementTable.getSelectionModel().getSelectedItem();
        if (s == null) return;

        try {
            DietarySupplementDAO dao = new DietarySupplementDAO();
            int id = Integer.parseInt(s.getSupplementId());
            if (dao.hasReferences(id)) {
                Alert warn = new Alert(Alert.AlertType.WARNING,
                        "Cannot delete \"" + s.getSupplementName() + "\" because it is referenced by existing batches.",
                        ButtonType.OK);
                warn.setHeaderText("Deletion Prevented");
                warn.showAndWait();
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete dietary supplement \"" + s.getSupplementName() + "\"?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("Confirm Deletion");
            confirm.showAndWait().ifPresent(btn -> {
                if (btn == ButtonType.YES) {
                    try {
                        dao.delete(id);
                        masterData.remove(s);
                    } catch (Exception e) {
                        new Alert(Alert.AlertType.ERROR, "Failed to delete supplement: " + e.getMessage(), ButtonType.OK).showAndWait();
                    }
                }
            });
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    private String formatVnd(double amount) {
        return currencyFormat.format((long) amount) + " VND";
    }
}
